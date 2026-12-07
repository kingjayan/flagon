package org.w3c.dom;

public interface Document extends Node {

    Element getDocumentElement();

    Element createElement(String tagName) throws DOMException;

    NodeList getElementsByTagName(String name);
}
