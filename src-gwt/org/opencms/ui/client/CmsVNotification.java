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

import org.opencms.gwt.client.util.CmsDomUtil;
import org.opencms.gwt.shared.CmsGwtConstants;

import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.NodeList;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.user.client.DOM;
import com.google.gwt.user.client.Event;
import com.vaadin.client.ui.VNotification;

/**
 * Notification widget with keyboard dismissal and support for clickable links.<p>
 */
public class CmsVNotification extends VNotification {

    /**
     * @see com.vaadin.client.ui.VNotification#onEventPreview(com.google.gwt.user.client.Event)
     */
    @Override
    public boolean onEventPreview(Event event) {

        int type = DOM.eventGetType(event);
        if ((type == Event.ONCLICK) || (type == Event.ONTOUCHEND)) {
            Element target = DOM.eventGetTarget(event);
            NodeList<Element> links = CmsDomUtil.querySelectorAll(
                "." + CmsGwtConstants.CLASS_NOTIFICATION_CLICKABLE_LINKS + " a[href]",
                getElement());
            for (int i = 0; i < links.getLength(); i++) {
                if (links.getItem(i).isOrHasChild(target)) {
                    return true;
                }
            }
        }
        if ((type == Event.ONKEYDOWN) && (event.getKeyCode() == KeyCodes.KEY_ENTER)) {
            hide();
            return false;
        } else {
            return super.onEventPreview(event);
        }
    }

}
