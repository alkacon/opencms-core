/*
 * This library is part of OpenCms -
 * the Open Source Content Management System
 *
 * Copyright (C) Alkacon Software (https://www.alkacon.com)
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

package org.opencms.ade.configuration;

import org.opencms.ade.contenteditor.CmsContentTypeVisitor;
import org.opencms.file.CmsFile;
import org.opencms.file.CmsObject;
import org.opencms.file.types.I_CmsResourceType;
import org.opencms.main.OpenCms;
import org.opencms.module.CmsModule;
import org.opencms.test.OpenCmsTestRunner;
import org.opencms.xml.CmsXmlContentDefinition;
import org.opencms.xml.CmsXmlEntityResolver;
import org.opencms.xml.types.CmsXmlNestedContentDefinition;
import org.opencms.xml.types.I_CmsXmlSchemaType;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;

/**
 * Tests involving the resource types from the org.opencms.base module.
 *
 */
public class TestBaseModule extends OpenCmsTestRunner {

    static {

        CmsConfigurationCache.DEBUG = true;
    }

    /**
     * @see org.opencms.test.OpenCmsTestRunner#$openCmsSetUp(org.junit.jupiter.api.TestInfo)
     */
    @Override
    @BeforeAll
    public void $openCmsSetUp(TestInfo testInfo) {

        setupOpenCms(testInfo, null, null, "WEB-INF/config.base-module", List.of(MODULE_OPENCMS_BASE));
    }

    /**
     * Tests that most labels in the base module's content types are defined.
     *
     * @throws Exception if something goes wrong
     */
    @Test
    public void testEditorLabels() throws Exception {

        CmsObject cms = getCmsObject();
        // These types have dedicated editors with their own labels.
        Set<String> schemaBlacklist = new HashSet<>(
            Arrays.asList(
                "/system/modules/org.opencms.ade.containerpage/schemas/container_page.xsd",
                "/system/modules/org.opencms.ade.containerpage/schemas/group_container.xsd",
                "/system/modules/org.opencms.ade.containerpage/schemas/inheritance_config.xsd",
                "/system/modules/org.opencms.ade.config/schemas/bundledescriptor.xsd"));
        CmsModule base = OpenCms.getModuleManager().getModule(MODULE_OPENCMS_BASE);

        CmsXmlEntityResolver entityResolver = new CmsXmlEntityResolver(cms);
        // Formatter widgets read the sitemap configuration while the visitor collects editor labels.
        CmsFile configFile = cms.readFile("/system/modules/org.opencms.base/copyresources/sitemap.config");
        for (I_CmsResourceType type : base.getResourceTypes()) {
            String schema = type.getConfiguration().getString("schema", null);
            if ((schema != null) && !schemaBlacklist.contains(schema)) {
                CmsXmlContentDefinition contentDef = CmsXmlContentDefinition.unmarshal(
                    "opencms:/" + schema,
                    entityResolver);
                CmsContentTypeVisitor visitor = new CmsContentTypeVisitor(cms, configFile, Locale.ENGLISH);
                visitor.visitTypes(contentDef, Locale.ENGLISH);
                checkContentDefinition(visitor, schema, contentDef);
            }
        }
    }

    /**
     * Waits until the configuration update task has been run.<p>
     *
     * @param online true if we should wait for the Online task, false for the Offline task
     */
    public void waitForUpdate(boolean online) {

        OpenCms.getADEManager().getCache(online).getWaitHandleForUpdateTask().enter(0);
    }

    /**
     * Helper method for checking that the labels are defined.
     *
     * @param visitor the visitor to use
     * @param schema the original resource type's schema
     * @param contentDef the current content definition
     *
     * @throws Exception if something goes wrong
     */
    private void checkContentDefinition(
        CmsContentTypeVisitor visitor,
        String schema,
        CmsXmlContentDefinition contentDef)
    throws Exception {

        for (I_CmsXmlSchemaType typeEntry : contentDef.getTypeSequence()) {
            String label = visitor.getLabel(typeEntry, null);
            if (label == null) {
                fail(schema + ": missing label for " + contentDef.getInnerName() + "." + typeEntry.getName());
            }
            if (typeEntry instanceof CmsXmlNestedContentDefinition) {
                checkContentDefinition(
                    visitor,
                    schema,
                    ((CmsXmlNestedContentDefinition)typeEntry).getNestedContentDefinition());
            }
        }
    }

}
