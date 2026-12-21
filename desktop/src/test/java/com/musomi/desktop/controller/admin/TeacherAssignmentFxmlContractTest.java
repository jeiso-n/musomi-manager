package com.musomi.desktop.controller.admin;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

class TeacherAssignmentFxmlContractTest {

    @Test
    void assignmentFormDefinesStreamSelectorAndScopeColumn() throws Exception {
        try (InputStream fxml = getClass().getResourceAsStream("/fxml/admin/teacher-assignments.fxml")) {
            assertNotNull(fxml, "Teacher Assignments FXML must be available on the classpath");

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);

            Document document = factory.newDocumentBuilder().parse(fxml);
            assertTrue(hasFxId(document, "ComboBox", "streamComboBox"),
                    "TeacherAssignmentController injects streamComboBox, so the FXML must define it");
            assertTrue(hasFxId(document, "TableColumn", "streamColumn"),
                    "TeacherAssignmentController injects streamColumn, so the FXML must define it");
        }
    }

    private boolean hasFxId(Document document, String elementName, String fxId) {
        NodeList elements = document.getElementsByTagName(elementName);
        for (int i = 0; i < elements.getLength(); i++) {
            Element element = (Element) elements.item(i);
            if (fxId.equals(element.getAttributeNS("http://javafx.com/fxml/1", "id"))) {
                return true;
            }
        }
        return false;
    }
}
