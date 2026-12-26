/*
 *      Copyright 2001-2004 Fraunhofer Gesellschaft, Munich, Germany, for its 
 *      Fraunhofer Institute Computer Architecture and Software Technology
 *      (FIRST), Berlin, Germany
 *      
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */


package org.radeox.filter;

import org.radeox.api.engine.context.InitialRenderContext;
import org.radeox.api.engine.context.RenderContext;
import org.radeox.engine.context.BaseInitialRenderContext;
import org.radeox.filter.context.FilterContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Turns wiki text into HTML: every filter gets what the one before it made of the text.
 *
 * @author Stephan J. Schmidt
 */
public class FilterPipe {
  private static final Logger LOG = LoggerFactory.getLogger(FilterPipe.class);

  public static final String FIRST_IN_PIPE = "all";
  public static final String[] EMPTY_BEFORE = {};
  public static final String[] NO_REPLACES = {};
  public static final String[] FIRST_BEFORE = {FIRST_IN_PIPE};

  private final InitialRenderContext initialContext;
  private final List<Filter> activeFilters = new ArrayList<>();

  public FilterPipe() {
    this(new BaseInitialRenderContext());
  }

  public FilterPipe(InitialRenderContext context) {
    initialContext = context;
  }

  /** Call this after the last addFilter(), it removes the filters that others replace. */
  public void init() {
    for (Filter filter : new ArrayList<>(activeFilters)) {
      for (String replaced : filter.replaces()) {
        removeFilter(replaced);
      }
    }
  }

  public void removeFilter(String filterClass) {
    activeFilters.removeIf(filter -> filter.getClass().getName().equals(filterClass));
  }

  /** Adds the filter at the end or in front of those that it names with before(). */
  public void addFilter(Filter filter) {
    filter.setInitialContext(initialContext);

    List<String> before = Arrays.asList(filter.before());
    if (before.contains(FIRST_IN_PIPE)) {
      activeFilters.add(0, filter);
      return;
    }
    int position = before.stream().mapToInt(this::index).filter(index -> index != -1).min().orElse(activeFilters.size());
    activeFilters.add(position, filter);
  }

  /** @return the position of the filter or -1 */
  public int index(String filterName) {
    for (int i = 0; i < activeFilters.size(); i++) {
      if (filterName.equals(activeFilters.get(i).getClass().getName())) {
        return i;
      }
    }
    return -1;
  }

  /**
   * Applies all filters. The result can only be cached if every filter that changed something
   * allows it.
   */
  public String filter(String input, FilterContext context) {
    String output = input;
    RenderContext renderContext = context.getRenderContext();
    for (Filter filter : activeFilters) {
      try {
        renderContext.setCacheable(filter instanceof CacheFilter);
        String filtered = filter.filter(output, context);
        if (output.equals(filtered)) {
          renderContext.setCacheable(true);
        }
        if (null == filtered) {
          LOG.warn("{} returned nothing", filter);
        } else {
          output = filtered;
        }
        renderContext.commitCache();
      } catch (Exception e) {
        LOG.warn("unable to apply {}", filter, e);
      }
    }
    return output;
  }

  public Filter getFilter(int index) {
    return activeFilters.get(index);
  }
}
