/*
 * This file is part of "SnipSnap Radeox Rendering Engine".
 *
 * Copyright (c) 2002 Stephan J. Schmidt, Matthias L. Jugel
 * All Rights Reserved.
 *
 * Please visit http://radeox.org/ for updates and contact.
 *
 * --LICENSE NOTICE--
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 * --LICENSE NOTICE--
 */

package org.snipsnap.examples;

import org.snipsnap.snip.attachment.Attachment;
import org.snipsnap.snip.attachment.storage.AttachmentStorage;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps attachments in memory, with the location as key. Part of docs/developer-guide.adoc.
 *
 * @author Stephan J. Schmidt
 */
// tag::code[]
public class MapAttachmentStorage implements AttachmentStorage {
  private final Map<String, ByteArrayOutputStream> storage = new ConcurrentHashMap<>();

  public boolean exists(Attachment attachment) {
    return storage.containsKey(attachment.getLocation());
  }

  public OutputStream getOutputStream(Attachment attachment) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    storage.put(attachment.getLocation(), out);
    return out;
  }

  public InputStream getInputStream(Attachment attachment) throws IOException {
    ByteArrayOutputStream out = storage.get(attachment.getLocation());
    if (out == null) {
      throw new FileNotFoundException(attachment.getLocation());
    }
    return new ByteArrayInputStream(out.toByteArray());
  }

  public void delete(Attachment attachment) {
    storage.remove(attachment.getLocation());
  }

  public void copy(Attachment from, Attachment to) throws IOException {
    try (InputStream in = getInputStream(from); OutputStream out = getOutputStream(to)) {
      in.transferTo(out);
    }
  }

  public boolean verify(Attachment attachment) {
    return exists(attachment);
  }
}
// end::code[]
