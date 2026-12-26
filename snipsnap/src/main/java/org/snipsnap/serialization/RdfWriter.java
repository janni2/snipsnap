/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2002 Stephan J. Schmidt, Matthias L. Jugel
 * All Rights Reserved.
 *
 * Please visit http://snipsnap.org/ for updates and contact.
 *
 * --LICENSE NOTICE--
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 675 Mass Ave, Cambridge, MA 02139, USA.
 * --LICENSE NOTICE--
 */

package org.snipsnap.serialization;

import org.snipsnap.snip.attachment.Attachment;
import org.snipsnap.api.label.Label;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipLink;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import java.io.Writer;
import java.util.Collection;
import java.util.Iterator;

/**
 * Describes a snip, its comments, links, attachments and labels as RDF/XML.
 */
public class RdfWriter {
  private final static String RDF = "http://www.w3.org/1999/02/22-rdf-syntax-ns#";
  private final static String SNIP = "http://snipsnap.org/rdf/snip-schema#";
  private final static String LABEL = "http://snipsnap.org/rdf/label-schema#";

  private final String url;
  private final XMLStreamWriter xml;

  /**
   * @param url the address of the application
   */
  public RdfWriter(Writer writer, String url) throws XMLStreamException {
    this.url = url;
    this.xml = XMLOutputFactory.newInstance().createXMLStreamWriter(writer);
  }

  public void write(Snip snip) throws XMLStreamException {
    xml.writeStartDocument("UTF-8", "1.0");
    xml.writeStartElement("rdf", "RDF", RDF);
    xml.writeNamespace("rdf", RDF);
    xml.writeNamespace("s", SNIP);
    xml.writeNamespace("l", LABEL);

    startSnip("Snip", snip);
    xml.writeStartElement("s", "comments", SNIP);
    startBag();
    for (Object comment : snip.getComments().getComments()) {
      xml.writeStartElement("rdf", "li", RDF);
      startSnip("Comment", (Snip) comment);
      reference("s", "commentedSnip", SNIP, uri(snip.getNameEncoded()));
      xml.writeEndElement();
      xml.writeEndElement();
    }
    endBag();

    xml.writeStartElement("s", "snipLinks", SNIP);
    startBag();
    for (Iterator<String> links = snip.getSnipLinks().iterator(); links.hasNext();) {
      reference("rdf", "li", RDF, uri(SnipLink.encode(links.next())));
    }
    endBag();

    xml.writeStartElement("s", "attachments", SNIP);
    startBag();
    for (Object attachment : snip.getAttachments().getAll()) {
      write(snip, (Attachment) attachment);
    }
    endBag();

    writeLabels(snip.getLabels().getAll());
    xml.writeEndElement();
    xml.writeEndElement();
    xml.writeEndDocument();
    xml.flush();
  }

  /** Leaves the element open for further properties. */
  private void startSnip(String type, Snip snip) throws XMLStreamException {
    xml.writeStartElement("s", type, SNIP);
    xml.writeAttribute("rdf", RDF, "about", uri(snip.getNameEncoded()));
    property("name", snip.getName());
    property("content", snip.getContent());
    property("cUser", snip.getCUser());
    property("oUser", snip.getOUser());
    property("mUser", snip.getMUser());
    property("mTime", snip.getMTime());
    property("cTime", snip.getCTime());
  }

  private void write(Snip snip, Attachment attachment) throws XMLStreamException {
    xml.writeStartElement("rdf", "li", RDF);
    xml.writeStartElement("s", "Attachment", SNIP);
    xml.writeAttribute("rdf", RDF, "about",
                       url + "/space/" + snip.getNameEncoded() + "/" + SnipLink.encode(attachment.getName()));
    property("fileName", attachment.getName());
    property("contentType", attachment.getContentType());
    property("size", attachment.getSize());
    property("date", attachment.getDate());
    xml.writeEndElement();
    xml.writeEndElement();
  }

  private void writeLabels(Collection<Label> labels) throws XMLStreamException {
    xml.writeStartElement("l", "snipLabels", LABEL);
    startBag();
    for (Object o : labels) {
      Label label = (Label) o;
      xml.writeStartElement("rdf", "li", RDF);
      xml.writeStartElement("l", label.getType(), LABEL);
      property("name", label.getName());
      property("value", label.getValue());
      xml.writeEndElement();
      xml.writeEndElement();
    }
    endBag();
  }

  private void property(String name, Object value) throws XMLStreamException {
    if (null != value) {
      xml.writeStartElement("s", name, SNIP);
      // control characters are not allowed in XML
      xml.writeCharacters(value.toString().replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\uFFFE\\uFFFF]", ""));
      xml.writeEndElement();
    }
  }

  private void reference(String prefix, String name, String namespace, String uri) throws XMLStreamException {
    xml.writeEmptyElement(prefix, name, namespace);
    xml.writeAttribute("rdf", RDF, "resource", uri);
  }

  private void startBag() throws XMLStreamException {
    xml.writeStartElement("rdf", "Bag", RDF);
  }

  private void endBag() throws XMLStreamException {
    xml.writeEndElement();
    xml.writeEndElement();
  }

  private String uri(String encodedName) {
    return url + "/rdf#" + encodedName;
  }
}
