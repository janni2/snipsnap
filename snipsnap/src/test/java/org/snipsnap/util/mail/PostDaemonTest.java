package org.snipsnap.util.mail;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Fetches mails from a small POP3 server. */
public class PostDaemonTest {
  private final List<PostDaemon.Post> posts = new ArrayList<>();

  /** @return the numbers of the deleted mails */
  private Set<Integer> fetch(PostDaemon.Weblog weblog, String... mails) throws Exception {
    try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
      CompletableFuture<Set<Integer>> deleted = CompletableFuture.supplyAsync(() -> serve(server, mails));
      PostDaemon.fetch("127.0.0.1", server.getLocalPort(), "blog", "pop3", "secret", weblog);
      return deleted.get();
    }
  }

  private static Set<Integer> serve(ServerSocket server, String[] mails) {
    Set<Integer> deleted = new TreeSet<>();
    try (Socket socket = server.accept();
         BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.ISO_8859_1));
         OutputStream out = socket.getOutputStream()) {
      answer(out, "+OK");
      for (String line = in.readLine(); line != null; line = in.readLine()) {
        String[] command = line.split(" ");
        switch (command[0]) {
          case "CAPA" -> answer(out, "-ERR");
          case "STAT" -> answer(out, "+OK " + mails.length + " 1000");
          case "LIST" -> answer(out, "+OK " + command[1] + " 1000");
          case "RETR", "TOP" -> answer(out, "+OK\r\n" + mails[Integer.parseInt(command[1]) - 1].replace("\n", "\r\n") + "\r\n.");
          case "DELE" -> {
            deleted.add(Integer.parseInt(command[1]));
            answer(out, "+OK");
          }
          default -> answer(out, "+OK");
        }
        if ("QUIT".equals(command[0])) {
          break;
        }
      }
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
    return deleted;
  }

  private static void answer(OutputStream out, String text) throws IOException {
    out.write((text + "\r\n").getBytes(StandardCharsets.ISO_8859_1));
  }

  private PostDaemon.Post read(String mail) throws Exception {
    posts.clear();
    assertEquals(Set.of(1), fetch(posts::add, mail));
    assertEquals(1, posts.size());
    return posts.get(0);
  }

  @Test
  public void testOnlyMailsWithThePasswordArePosted() throws Exception {
    assertEquals(Set.of(2, 4), fetch(posts::add,
        "From: a@example.org\n\nno subject",
        "Subject: secret  without sender\n\nfirst",
        "Subject: something secret\n\nwrong password",
        "From: a@example.org\nSubject: =?UTF-8?Q?secret_gr=C3=BCn?=\n\nlast"));
    assertEquals(List.of("without sender", "grün"), posts.stream().map(PostDaemon.Post::title).toList());
    assertEquals("first", posts.get(0).text().trim());
  }

  @Test
  public void testFailedPostsAreKeptAndDoNotStopTheOthers() throws Exception {
    assertEquals(Set.of(2), fetch(post -> {
      if (post.title().equals("one")) {
        throw new IllegalStateException("broken");
      }
      posts.add(post);
    }, "Subject: secret one\n\n1", "Subject: secret two\n\n2"));
    assertEquals(1, posts.size());
  }

  @Test
  public void testText() throws Exception {
    assertEquals("upper", read("Subject: secret\nContent-Type: TEXT/PLAIN\n\nupper").text().trim());
    assertEquals("caf\u00e9", read("Subject: secret\nContent-Type: text/plain; charset=unknown\n"
        + "Content-Transfer-Encoding: quoted-printable\n\ncaf=E9").text().trim());
    assertEquals("one & two\nthree", read("Subject: secret\nContent-Type: text/html\n\n"
        + "<html><head><title>x</title></head><p>one &amp;\n<b>two</b><br/>three</p></html>").text().trim());
    assertEquals("plain", read("Subject: secret\nContent-Type: multipart/alternative; boundary=X\n\n"
        + "--X\nContent-Type: text/plain\n\nplain\n--X\nContent-Type: text/html\n\n<b>html</b>\n--X--").text().trim());
  }

  @Test
  public void testImages() throws Exception {
    String image = "Content-Transfer-Encoding: base64\nContent-Disposition: attachment; filename=\"%s\"\n\nAQID\n--X";
    PostDaemon.Post post = read("Subject: secret\nContent-Type: multipart/mixed; boundary=X\n\n--X\nContent-Type: text/plain\n\ntext\n--X\n"
        + "Content-Type: image/png\n" + image.formatted("../../my pic}.png") + "\n"
        + "Content-Type: IMAGE/JPEG\n" + image.formatted("") + "--");
    assertEquals(List.of("image-1-my_pic_.png", "image-2.jpeg"), post.images().stream().map(PostDaemon.Image::name).toList());
    assertEquals("image/jpeg", post.images().get(1).type());
    assertArrayEquals(new byte[]{1, 2, 3}, post.images().get(0).data());
    assertTrue(post.text().contains("{image:image-1-my_pic_.png}"), post.text());
  }
}
