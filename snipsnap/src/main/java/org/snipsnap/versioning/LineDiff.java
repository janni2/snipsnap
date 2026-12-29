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

package org.snipsnap.versioning;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Compares two texts line by line, after Paul Heckel, "A technique for isolating differences between files".
 *
 * Lines which are in both texts exactly once belong together. From there the lines before and after are compared,
 * that finds the others. What is left was added or removed, and blocks in a different order were moved.
 */
public class LineDiff {
  private static final int NONE = -1;

  private final List<String> oldLines;
  private final List<String> newLines;
  /** For each line the same one in the other text. */
  private final int[] inNew;
  private final int[] inOld;

  private final List<ChangeInfo> changes = new ArrayList<>();
  /** The change which gets the next lines, null after lines that are the same. */
  private String type;
  private int from;
  private List<String> lines;
  private int removedLines;

  private LineDiff(String oldText, String newText) {
    oldLines = oldText.lines().toList();
    newLines = newText.lines().toList();
    inNew = new int[oldLines.size()];
    inOld = new int[newLines.size()];
    Arrays.fill(inNew, NONE);
    Arrays.fill(inOld, NONE);
  }

  public static List<ChangeInfo> compare(String oldText, String newText) {
    LineDiff diff = new LineDiff(oldText, newText);
    diff.matchUniqueLines();
    diff.matchFollowingLines();
    diff.matchPrecedingLines();
    diff.collectChanges();
    return diff.changes;
  }

  private void matchUniqueLines() {
    Map<String, Integer> oldPositions = uniquePositions(oldLines);
    uniquePositions(newLines).forEach((line, newLine) -> {
      Integer oldLine = oldPositions.get(line);
      if (newLine != NONE && oldLine != null && oldLine != NONE) {
        match(oldLine, newLine);
      }
    });
  }

  /** @return where each line is, NONE if it is there more than once */
  private static Map<String, Integer> uniquePositions(List<String> lines) {
    Map<String, Integer> positions = new HashMap<>();
    for (int i = 0; i < lines.size(); i++) {
      positions.merge(lines.get(i), i, (first, second) -> NONE);
    }
    return positions;
  }

  private void matchFollowingLines() {
    matchIfSame(0, 0);
    for (int newLine = 0; newLine < inOld.length; newLine++) {
      if (inOld[newLine] != NONE) {
        matchIfSame(inOld[newLine] + 1, newLine + 1);
      }
    }
  }

  private void matchPrecedingLines() {
    matchIfSame(inNew.length - 1, inOld.length - 1);
    for (int newLine = inOld.length - 1; newLine >= 0; newLine--) {
      if (inOld[newLine] != NONE) {
        matchIfSame(inOld[newLine] - 1, newLine - 1);
      }
    }
  }

  private void matchIfSame(int oldLine, int newLine) {
    if (oldLine >= 0 && oldLine < inNew.length && newLine >= 0 && newLine < inOld.length
      && inNew[oldLine] == NONE && inOld[newLine] == NONE && oldLines.get(oldLine).equals(newLines.get(newLine))) {
      match(oldLine, newLine);
    }
  }

  private void match(int oldLine, int newLine) {
    inNew[oldLine] = newLine;
    inOld[newLine] = oldLine;
  }

  private void collectChanges() {
    boolean[] moved = new boolean[inNew.length];
    int oldLine = 0;
    int newLine = 0;
    while (oldLine < inNew.length || newLine < inOld.length) {
      boolean removed = oldLine < inNew.length && inNew[oldLine] == NONE;
      boolean added = newLine < inOld.length && inOld[newLine] == NONE;
      if (removed) {
        add(added ? ChangeInfo.CHANGE : ChangeInfo.DELETE, oldLine, oldLines.get(oldLine));
        removedLines++;
        oldLine++;
      } else if (added) {
        // the new lines of a change follow the old ones
        add(ChangeInfo.CHANGE.equals(type) ? type : ChangeInfo.INSERT, oldLine, newLines.get(newLine));
        newLine++;
      } else if (newLine == inOld.length || oldLine < inNew.length && moved[oldLine]) {
        finishChange();
        oldLine += blockLength(oldLine);
      } else if (oldLine < inNew.length && inNew[oldLine] == newLine) {
        finishChange();
        int length = blockLength(oldLine);
        oldLine += length;
        newLine += length;
      } else {
        finishChange();
        int movedFrom = inOld[newLine];
        int length = blockLength(movedFrom);
        if (oldLine < inNew.length && blockLength(oldLine) < length) {
          // the smaller block was moved, it follows later in the new text
          oldLine += blockLength(oldLine);
        } else {
          moved[movedFrom] = true;
          changes.add(new ChangeInfo(ChangeInfo.MOVE, movedFrom + 1, oldLine + 1,
                                     newLines.subList(newLine, newLine + length), 0));
          newLine += length;
        }
      }
    }
    finishChange();
  }

  /** How many lines from this one on follow each other in both texts. */
  private int blockLength(int oldLine) {
    int end = oldLine + 1;
    while (end < inNew.length && inNew[end] != NONE && inNew[end] == inNew[end - 1] + 1) {
      end++;
    }
    return end - oldLine;
  }

  private void add(String type, int oldLine, String line) {
    if (!type.equals(this.type)) {
      finishChange();
      this.type = type;
      from = oldLine + 1;
      lines = new ArrayList<>();
      removedLines = 0;
    }
    lines.add(line);
  }

  private void finishChange() {
    if (type != null) {
      changes.add(new ChangeInfo(type, from, from, lines, removedLines));
      type = null;
    }
  }
}
