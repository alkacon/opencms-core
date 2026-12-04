/*
 * This library is part of OpenCms -
 * the Open Source Content Management System
 *
 * Copyright (c) Alkacon Software GmbH & Co. KG (https://www.alkacon.com)
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * For further information about Alkacon Software, please see the
 * company website: https://www.alkacon.com
 *
 * For further information about OpenCms, please see the
 * project website: https://www.opencms.org
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */

package org.opencms.ui.client;

import org.opencms.ui.components.CmsExtendedSiteSelector;

import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.Style;
import com.google.gwt.dom.client.Style.Unit;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.dom.client.KeyDownEvent;
import com.vaadin.client.data.DataChangeHandler;
import com.vaadin.client.data.DataSource;
import com.vaadin.client.event.InputEvent;
import com.vaadin.client.ui.VComboBox;
import com.vaadin.client.ui.combobox.ComboBoxConnector;
import com.vaadin.shared.Registration;
import com.vaadin.shared.ui.Connect;

import elemental.json.JsonObject;

/** Keeps the site selector menu busy until Vaadin has rendered the latest filter. */
@Connect(CmsExtendedSiteSelector.class)
public class CmsExtendedSiteSelectorConnector extends ComboBoxConnector {

    private static final long serialVersionUID = 1L;

    /** The most recent filter requested by the widget. */
    private String m_requestedFilter = "";

    /** The filter whose rows we are waiting for. Only one filter is sent at a time. */
    private String m_pendingFilter;

    /** Escape can close the menu while Vaadin still has a deferred popup update. */
    private boolean m_dismissed;

    /** Registration for the data handler. */
    private Registration m_dataRegistration;

    /**
     * @see com.vaadin.client.ui.AbstractComponentConnector#createWidget()
     */
    @Override
    public VComboBox createWidget() {

        VComboBox widget = new VComboBox() {

            @Override
            public void filterOptions(int page, String filter) {

                m_dismissed = false;
                super.filterOptions(page, filter);
            }

            @Override
            public void onKeyDown(KeyDownEvent event) {

                if (m_pendingFilter != null) {
                    switch (event.getNativeKeyCode()) {
                        case KeyCodes.KEY_ESCAPE:
                            m_dismissed = true;
                            break;
                        case KeyCodes.KEY_ENTER:
                        case KeyCodes.KEY_UP:
                        case KeyCodes.KEY_DOWN:
                        case KeyCodes.KEY_PAGEUP:
                        case KeyCodes.KEY_PAGEDOWN:
                            event.preventDefault();
                            event.stopPropagation();
                            return;
                        case KeyCodes.KEY_TAB:
                            // Allow normal focus traversal without committing a suggestion.
                            event.stopPropagation();
                            return;
                        default:
                            break;
                    }
                }
                super.onKeyDown(event);
            }

            @Override
            public void onSuggestionSelected(ComboBoxSuggestion suggestion) {

                if ((m_pendingFilter == null) && !isWorkPending() && currentSuggestions.contains(suggestion)) {
                    super.onSuggestionSelected(suggestion);
                }
            }
        };
        // Input also covers paste, cut, and edits made before keyup.
        widget.tb.addDomHandler(event -> widget.filterOptions(0), InputEvent.getType());
        return widget;
    }

    /**
     * @see com.vaadin.client.ui.combobox.ComboBoxConnector#onUnregister()
     */
    @Override
    public void onUnregister() {

        m_dataRegistration.remove();
        super.onUnregister();
    }

    /**
     * @see com.vaadin.client.ui.combobox.ComboBoxConnector#setDataSource(com.vaadin.client.data.DataSource)
     */
    @Override
    public void setDataSource(DataSource<JsonObject> dataSource) {

        super.setDataSource(dataSource);
        // Vaadin registers its menu renderer first. Cached rows can also trigger this callback
        // while a request is outstanding, so check the server's acknowledged filter.
        m_dataRegistration = dataSource.addDataChangeHandler(new DataChangeHandler() {

            public void dataAdded(int firstRowIndex, int numberOfRows) { /* handled in dataAvailable */ }

            public void dataAvailable(int firstRowIndex, int numberOfRows) {

                if (m_dismissed) {
                    getWidget().suggestionPopup.hide();
                }
                if ((m_pendingFilter != null) && m_pendingFilter.equals(getState().currentFilterText)) {
                    m_pendingFilter = null;
                    setFilter(m_requestedFilter);
                }
            }

            public void dataRemoved(int firstRowIndex, int numberOfRows) { /* handled in dataAvailable */ }

            public void dataUpdated(int firstRowIndex, int numberOfRows) { /* handled in dataAvailable */ }

            public void resetDataAndSize(int estimatedNewDataSize) { /* wait for dataAvailable */ }
        });
    }

    /**
     * @see com.vaadin.client.ui.combobox.ComboBoxConnector#setFilter(java.lang.String)
     */
    @Override
    protected void setFilter(String filter) {

        m_requestedFilter = filter;
        if (m_pendingFilter != null) {
            return;
        }
        // Vaadin starts with a null filter. Opening the unfiltered menu uses the same rows.
        String serverFilter = getState().currentFilterText;
        VComboBox.SuggestionPopup popup = getWidget().suggestionPopup;
        Element content = popup.menu.getElement().getParentElement();
        Style style = content.getStyle();
        if (!filter.equals(serverFilter == null ? "" : serverFilter)) {
            // Keep clicks on former rows inside the popup when an intermediate reply shortens the list.
            if (popup.isShowing()) {
                style.setProperty("minHeight", content.getOffsetHeight(), Unit.PX);
            }
            m_pendingFilter = filter;
            super.setFilter(filter);
        } else if (!style.getProperty("minHeight").isEmpty()) {
            style.clearProperty("minHeight");
            if (popup.isShowing()) {
                // Realign a popup which Vaadin positioned above the field using the reserved height.
                popup.setPosition(popup.getOffsetWidth(), popup.getOffsetHeight());
            }
        }
        popup.menu.getElement().setAttribute("aria-busy", String.valueOf(m_pendingFilter != null));
    }
}
