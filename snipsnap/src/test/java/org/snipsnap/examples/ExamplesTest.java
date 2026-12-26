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

package org.snipsnap.examples;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.snipsnap.api.app.Application;
import org.snipsnap.api.render.context.SnipRenderContext;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.user.User;
import org.snipsnap.render.filter.context.SnipFilterContext;
import org.snipsnap.render.macro.SnipMacro;
import org.snipsnap.render.macro.parameter.SnipMacroParameter;
import org.snipsnap.snip.SnipImpl;
import org.snipsnap.snip.SnipTestSupport;
import org.snipsnap.snip.attachment.Attachment;
import org.snipsnap.snip.attachment.Attachments;
import org.snipsnap.snip.attachment.storage.AttachmentStorage;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** The examples of docs/developer-guide.adoc have to work. */
public class ExamplesTest extends SnipTestSupport {
  private final Snip snip = new SnipImpl("Q&A", "content");

  @BeforeEach
  protected void setUp() throws Exception {
    super.setUp();
    Application.get().setParameters(new HashMap<>());
    snip.setAttachments(new Attachments());
  }

  private String execute(SnipMacro macro) throws Exception {
    StringWriter writer = new StringWriter();
    macro.execute(writer, new SnipMacroParameter(new SnipRenderContext(snip, null)));
    return writer.toString();
  }

  @Test
  public void testHelloSnipMacro() throws Exception {
    assertEquals("Hello, my name is Q&#38;A", execute(new HelloSnipMacro()));
  }

  @Test
  public void testGreetUserMacro() throws Exception {
    User user = new User("alice", "secret", "");
    Application.get().setUser(user);
    assertEquals("Hello, alice", execute(new GreetUserMacro()));
    user.setGuest(true);
    assertEquals("Hello, unknown friend", execute(new GreetUserMacro()));
  }

  @Test
  public void testShowAttachmentsMacro() throws Exception {
    snip.getAttachments().addAttachment("notes.txt", "text/plain", 5, "Q&A/notes.txt");
    assertEquals("<ul><li>notes.txt, 5 bytes</li></ul>", execute(new ShowAttachmentsMacro()));
  }

  @Test
  public void testUserFilter() {
    snip.setMUser("alice");
    assertEquals("alice wrote:\n\ncontent", new UserFilter().filter("content", new SnipFilterContext(snip)));
  }

  @Test
  public void testAttachmentStorage() throws Exception {
    AttachmentStorage storage = new MapAttachmentStorage();
    byte[] data = "hello".getBytes(StandardCharsets.UTF_8);
    // tag::write[]
    Attachment attachment = snip.getAttachments()
        .addAttachment("notes.txt", "text/plain", data.length, "SnipName/notes.txt");
    try (OutputStream out = storage.getOutputStream(attachment)) {
      out.write(data);
    }
    // end::write[]
    // tag::read[]
    Attachment notes = snip.getAttachments().getAttachment("notes.txt");
    try (InputStream in = storage.getInputStream(notes)) {
      String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
      // end::read[]
      assertEquals("hello", text);
      // tag::read[]
    }
    // end::read[]
    storage.delete(notes);
    assertFalse(storage.exists(notes));
  }
}
