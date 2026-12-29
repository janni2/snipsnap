package org.snipsnap.proposal;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.snipsnap.api.config.Configuration;
import org.snipsnap.api.snip.Snip;
import org.snipsnap.api.snip.SnipSpace;
import org.snipsnap.api.user.User;
import org.snipsnap.snip.SnipFactory;
import org.snipsnap.snip.SnipTestSupport;
import org.snipsnap.snip.storage.FileProposalStorage;
import org.snipsnap.snip.storage.JDBCProposalStorage;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ProposalsTest extends SnipTestSupport {
  private static final LocalDate TODAY = LocalDate.now();
  private static final User ANNA = new User("anna", "", "");
  private static final User BEN = new User("ben", "", "");

  @TempDir
  Path directory;

  private final Map<String, Snip> pages = new HashMap<>();
  private final SnipSpace space = (SnipSpace) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{SnipSpace.class},
    (proxy, method, arguments) -> switch (method.getName()) {
      case "load" -> pages.get(arguments[0]);
      case "create" -> put((String) arguments[0], (String) arguments[1], 1);
      case "store" -> {
        Snip snip = (Snip) arguments[0];
        snip.setVersion(snip.getVersion() + 1);
        yield null;
      }
      default -> throw new UnsupportedOperationException(method.getName());
    });

  private Snip put(String name, String content, int version) {
    Snip snip = SnipFactory.createSnip(name, content);
    snip.setVersion(version);
    pages.put(name, snip);
    return snip;
  }

  private ProposalStorage storage(String kind) {
    if ("file".equals(kind)) {
      return new FileProposalStorage((Configuration) Proxy.newProxyInstance(getClass().getClassLoader(),
        new Class<?>[]{Configuration.class}, (proxy, method, arguments) -> directory.toString()));
    }
    JdbcDataSource h2 = new JdbcDataSource();
    h2.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    new JDBCProposalStorage(h2);
    return new JDBCProposalStorage(h2);
  }

  @ParameterizedTest
  @ValueSource(strings = {"file", "h2"})
  void proposalsAreStored(String kind) {
    startComponents();
    ProposalStorage storage = storage(kind);
    assertEquals(List.of(), new Proposals(storage, space).getAll());
    Proposal first = new Proposals(storage, space).propose("Käse", "a = \"b\"\n\n# ü\\\n", "Größe: 1", ANNA);
    assertEquals(List.of(first), storage.loadAll());
    Proposals proposals = new Proposals(storage, space);
    Proposal second = proposals.propose("Käse", "other", "", BEN);
    Proposal third = proposals.propose("käse", "new", "", ANNA);
    assertEquals(List.of("new", "other"), storage.loadAll().stream().map(Proposal::content).sorted().toList());
    assertEquals(storage.loadAll(), proposals.getAll());
    proposals.remove(second);
    assertEquals(List.of(third), proposals.getAll());
    assertTrue(proposals.get(second.id()).isEmpty());
    assertTrue(proposals.get(null).isEmpty());
  }

  @ParameterizedTest
  @ValueSource(strings = {"file", "h2"})
  void acceptedPagesAreChecked(String kind) {
    startComponents();
    Proposals proposals = new Proposals(storage(kind), space);
    Proposal created = proposals.propose("New", "---\nState: on\nChecked: 2020-01-01\n---\ntext", "", ANNA);
    assertTrue(created.isNewPage() && proposals.accept(created, BEN));
    assertEquals("---\nState: on\nAI agent: " + TODAY + ", [[anna]]\nChecked: " + TODAY + ", [[ben]]\n---\ntext", pages.get("New").getContent());
    assertFalse(proposals.accept(created, BEN));
    assertEquals(List.of(), proposals.getAll());

    Proposal changed = proposals.propose("New", "better", "", ANNA);
    assertEquals(1, changed.version());
    assertTrue(proposals.accept(changed, BEN));
    assertTrue(pages.get("New").getContent().endsWith("---\nbetter"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"file", "h2"})
  void changesOfOthersAreNotUndone(String kind) {
    startComponents();
    Proposals proposals = new Proposals(storage(kind), space);
    Snip page = put("Page", "old", 3);
    Proposal change = proposals.propose("Page", "text", "", ANNA);
    Proposal create = proposals.propose("Other", "text", "", ANNA);
    assertTrue(proposals.isCurrent(change) && proposals.isCurrent(create));
    page.setContent("by hand");
    page.setVersion(4);
    put("Other", "by hand", 1);
    for (Proposal proposal : List.of(change, create)) {
      assertFalse(proposals.accept(proposal, BEN));
      assertEquals("by hand", pages.get(proposal.page()).getContent());
    }
    pages.remove("Page");
    assertFalse(proposals.accept(change, BEN));
    assertEquals(2, proposals.getAll().size());
  }
}
