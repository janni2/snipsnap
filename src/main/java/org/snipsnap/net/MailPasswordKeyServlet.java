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
package org.snipsnap.net;

import org.snipsnap.api.app.Application;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.SnipLink;
import org.snipsnap.api.user.User;
import org.snipsnap.user.UserManager;
import org.snipsnap.user.PasswordService;
import org.snipsnap.user.UserManagerFactory;
import org.snipsnap.util.mail.Mail;
import org.snipsnap.api.container.Components;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Generates a password key to change the password. The key
 * is mailed to the user.
 *
 * @author Stephan J. Schmidt
 * @version $Id$
 */
public class MailPasswordKeyServlet extends HttpServlet {
  private final static String CHECK_INBOX = "Check your inbox. You should receive an email with"
                                             + " instructions soon if you registered with an Email.";

  public void doPost(HttpServletRequest request, HttpServletResponse response)
    throws ServletException, IOException {

    String login = request.getParameter("login");

    if (request.getParameter("cancel") == null) {
      UserManager um = UserManagerFactory.getInstance();
      org.snipsnap.api.user.User user = um.load(login);

      if (user == null) {
        // same answer as for existing users, to not reveal who is registered
        request.setAttribute("error", CHECK_INBOX);
        RequestDispatcher dispatcher = request.getRequestDispatcher("/exec/forgot.jsp");
        dispatcher.forward(request, response);
        return;
      }

      PasswordService passwordService = (PasswordService) Components.getComponent(PasswordService.class);
      String key = passwordService.getPassWordKey(user);
      Configuration configuration = Application.get().getConfiguration();
      String receiver = user.getEmail();
      if (receiver != null && receiver.length() > 0) {
        String subject = "Forgotten password";
        String url = configuration.getUrl("/exec/changepass.jsp?key=" + key);
        String content = "To change your password go to <a href=\"" + url +
          "\">" + url + "</a>";

        Mail.getInstance().sendMail(receiver, subject, content);
      } else {
        request.setAttribute("error", CHECK_INBOX);
        RequestDispatcher dispatcher = request.getRequestDispatcher("/exec/forgot.jsp");
        dispatcher.forward(request, response);
        return;
      }
    } else {
      org.snipsnap.api.config.Configuration config = org.snipsnap.api.app.Application.get().getConfiguration();
      response.sendRedirect(config.getUrl("/space/"+config.getStartSnip()));
      return;
    }


    request.setAttribute("error", CHECK_INBOX);
    RequestDispatcher dispatcher = request.getRequestDispatcher("/exec/forgot.jsp");
    dispatcher.forward(request, response);
  }
}
