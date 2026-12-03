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

package org.opencms.ade.contenteditor;

import org.opencms.acacia.shared.CmsEntity;
import org.opencms.acacia.shared.CmsType;
import org.opencms.ade.contenteditor.shared.CmsContentDefinition;
import org.opencms.i18n.CmsEncoder;
import org.opencms.test.OpenCmsTestRunner;
import org.opencms.util.CmsFileUtil;
import org.opencms.util.CmsUUID;
import org.opencms.xml.CmsXmlContentDefinition;
import org.opencms.xml.CmsXmlEntityResolver;
import org.opencms.xml.content.CmsXmlContent;
import org.opencms.xml.content.CmsXmlContentFactory;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.dom4j.Element;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.TestMethodOrder;

/**
 * Tests the content service for generating serializable XML content entities and type definitions and persisting those entities.<p>
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class TestCmsContentService extends OpenCmsTestRunner {

    /** The schema id. */
    private static final String SCHEMA_SYSTEM_ID_1 = "http://www.opencms.org/test1.xsd";

    /**
     * @see org.opencms.test.OpenCmsTestRunner#$openCmsSetUp(org.junit.jupiter.api.TestInfo)
     */
    @Override
    @BeforeAll
    public void $openCmsSetUp(TestInfo testInfo) {

        setupOpenCms(testInfo, "simpletest", "/");
    }

    /**
     * Tests the read entity method.<p>
     *
     * @throws Exception if something fails
     */
    @Test
    @Order(2)
    public void testReadEntity() throws Exception {

        CmsXmlEntityResolver resolver = new CmsXmlEntityResolver(null);
        String baseTypeName = "OpenCmsMultitest";
        CmsContentService service = new CmsContentService();
        service.setCms(getCmsObject());
        String content;
        // unmarshal content definition
        Locale locale = new Locale("en");
        content = CmsFileUtil.readFile(
            "org/opencms/xml/content/xmlcontent-definition-1.xsd",
            CmsEncoder.ENCODING_UTF_8);
        CmsXmlContentDefinition definition = CmsXmlContentDefinition.unmarshal(content, SCHEMA_SYSTEM_ID_1, resolver);
        baseTypeName = CmsContentService.getTypeUri(definition);
        content = CmsFileUtil.readFile("org/opencms/xml/content/xmlcontent-1.xml", CmsEncoder.ENCODING_UTF_8);
        CmsXmlEntityResolver.cacheSystemId(
            SCHEMA_SYSTEM_ID_1,
            definition.getSchema().asXML().getBytes(CmsEncoder.ENCODING_UTF_8));
        // now create the XML content
        CmsXmlContent xmlcontent = CmsXmlContentFactory.unmarshal(content, CmsEncoder.ENCODING_UTF_8, resolver);
        CmsContentTypeVisitor visitor = new CmsContentTypeVisitor(getCmsObject(), null, locale);
        visitor.visitTypes(definition, locale);
        CmsEntity result = null;

        if (xmlcontent.hasLocale(locale)) {
            Element element = xmlcontent.getLocaleNode(locale);
            result = service.readEntity(xmlcontent, element, locale, "myEntity", "", baseTypeName, visitor, null);
        }
        assertNotNull(result, "Result should not be null");
        // TODO: check out the result some more to ensure success
    }

    /**
     * Tests the read types method.<p>
     *
     * @throws Exception if something fails
     */
    @Test
    @Order(1)
    public void testReadTypes() throws Exception {

        CmsXmlEntityResolver resolver = new CmsXmlEntityResolver(null);
        String baseTypeName = "OpenCmsMultitest";
        CmsContentService service = new CmsContentService();
        service.setCms(getCmsObject());
        String content;
        // unmarshal content definition
        content = CmsFileUtil.readFile(
            "org/opencms/xml/content/xmlcontent-definition-1.xsd",
            CmsEncoder.ENCODING_UTF_8);
        CmsXmlContentDefinition definition = CmsXmlContentDefinition.unmarshal(content, SCHEMA_SYSTEM_ID_1, resolver);
        baseTypeName = CmsContentService.getTypeUri(definition);
        Map<String, CmsType> registeredTypes = service.readTypes(definition, new Locale("en"));

        assertFalse(registeredTypes.isEmpty(), "Registered types should not be empty");
        assertTrue(registeredTypes.containsKey(baseTypeName), "Registered types should contain type: " + baseTypeName);
        assertEquals(5, registeredTypes.size(), "Should contain 5 types, the base type and 4 simple types");
    }

    /** Verifies that a hidden field follows its nested entity through an editor round trip. */
    @Test
    public void testReorderWithHiddenFields() throws Exception {

        String schema = "http://www.opencms.org/editor-visibility.xsd";
        CmsXmlEntityResolver.cacheSystemId(
            "http://www.opencms.org/editor-visibility-item.xsd",
            CmsFileUtil.readFile("org/opencms/xml/content/xmlcontent-definition-1.xsd"));
        CmsXmlEntityResolver.cacheSystemId(
            schema,
            CmsFileUtil.readFile("org/opencms/ade/contenteditor/nested-visibility.xsd"));
        String xml = """
        <Lists xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:noNamespaceSchemaLocation="%s">
          <List language="en">
            <Item><String>hidden A</String><DateTime>1</DateTime></Item>
            <Item><String>hidden B</String><DateTime>2</DateTime></Item>
          </List>
        </Lists>
        """.formatted(schema);
        CmsXmlContent content = CmsXmlContentFactory.unmarshal(
            xml,
            CmsEncoder.ENCODING_UTF_8,
            new CmsXmlEntityResolver(null));
        Locale locale = Locale.ENGLISH;
        CmsContentTypeVisitor visitor = new CmsContentTypeVisitor(getCmsObject(), null, locale);
        visitor.visitTypes(content.getContentDefinition(), locale);
        CmsContentService service = new CmsContentService();
        service.setCms(getCmsObject());
        CmsEntity entity = service.readEntity(
            content,
            content.getLocaleNode(locale),
            locale,
            CmsContentDefinition.uuidToEntityId(new CmsUUID(), "en"),
            "",
            CmsContentService.getTypeUri(content.getContentDefinition()),
            visitor,
            null);
        String items = CmsContentService.getAttributeName("Item", entity.getTypeName());
        CmsEntity second = entity.getAttribute(items).getComplexValues().get(1);
        String hidden = CmsContentService.getAttributeName("String", second.getTypeName());
        assertFalse(visitor.getAttributeConfigurations().get(hidden).isVisible());
        assertEquals("hidden B", second.getAttribute(hidden).getSimpleValue());

        entity.removeAttributeValue(items, 1);
        entity.insertAttributeValue(items, second, 0);
        service.synchronizeLocaleIndependentFields(null, content, List.of(), List.of(entity), locale);
        assertEquals("2", content.getStringValue(getCmsObject(), "Item[1]/DateTime", locale));
        assertEquals("hidden B", content.getStringValue(getCmsObject(), "Item[1]/String", locale));
        assertEquals("hidden A", content.getStringValue(getCmsObject(), "Item[2]/String", locale));
    }
}
