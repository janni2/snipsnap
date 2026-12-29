/*
 * This file is part of "SnipSnap Wiki/Weblog".
 *
 * Copyright (c) 2002,2003 Fraunhofer Gesellschaft
 * Fraunhofer Institut for Computer Architecture and Software Technology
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
package org.snipsnap.net.admin;

import org.snipsnap.api.config.Configuration;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.List;
import java.util.Arrays;
import java.util.Locale;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.TimeZone;
import java.util.function.UnaryOperator;
import org.snipsnap.util.ResourceManager;

public class SetupLocalization implements SetupHandler {
  public String getName() {
    return "localization";
  }

  private final static List<String> countries = Arrays.asList(Locale.getISOCountries());
  private final static List<String> languages = Arrays.asList(Locale.getISOLanguages());

  @Override
  public Map<String, Object> getValues(HttpServletRequest request, Configuration config) {
    Locale shown = ResourceManager.getLocale("i18n.setup");
    return Map.of("countries", options(countries, code -> Locale.of("", code).getDisplayCountry(shown)),
      "languages", options(languages, code -> Locale.of(code).getDisplayLanguage(shown)),
      "timezones", timezones(), "date", example(config));
  }

  /** Codes and their names, sorted by the names. */
  private static Map<String, String> options(List<String> codes, UnaryOperator<String> name) {
    Map<String, String> options = new LinkedHashMap<>();
    codes.stream().sorted(Comparator.comparing(name)).forEach(code -> options.put(code, name.apply(code)));
    return options;
  }

  private static Map<String, String> timezones() {
    Map<String, String> timezones = new LinkedHashMap<>();
    for (int offset = -11; offset <= 12; offset++) {
      String name = "GMT%+03d".formatted(offset);
      timezones.put(name + ":00", ResourceManager.getString("i18n.setup", name));
    }
    return timezones;
  }

  private static String example(Configuration config) {
    try {
      return DateTimeFormatter.ofPattern(config.getWeblogDateFormat(), config.getLocale())
        .format(ZonedDateTime.now(TimeZone.getTimeZone(config.getTimezone()).toZoneId()));
    } catch (RuntimeException e) { // there is no format, or a wrong one
      return "???";
    }
  }

  public Map<String, String> setup(HttpServletRequest request, HttpServletResponse response, Configuration config, Map<String, String> errors) {
    String country = request.getParameter(Configuration.APP_COUNTRY);
    if (countries.contains(country)) {
      config.setCountry(country);
    } else {
      errors.put(Configuration.APP_COUNTRY, Configuration.APP_COUNTRY);
    }

    String language = request.getParameter(Configuration.APP_LANGUAGE);
    if (languages.contains(language)) {
      config.setLanguage(language);
    } else {
      errors.put(Configuration.APP_LANGUAGE, Configuration.APP_LANGUAGE);
    }
    config.setTimezone(request.getParameter(Configuration.APP_TIMEZONE));
    config.setWeblogDateFormat(request.getParameter(Configuration.APP_WEBLOGDATEFORMAT));
    try {
      DateTimeFormatter.ofPattern(config.getWeblogDateFormat()).format(ZonedDateTime.now());
    } catch (RuntimeException e) { // there is no format, or a wrong one
      errors.put(Configuration.APP_WEBLOGDATEFORMAT, Configuration.APP_WEBLOGDATEFORMAT);
    }
    String geoCoordinates = request.getParameter(Configuration.APP_GEOCOORDINATES);
    if (null != geoCoordinates && !"".equals(geoCoordinates)) {
      config.setGeoCoordinates(geoCoordinates);
      int commaIdx = geoCoordinates.indexOf(',');
      if (commaIdx > 0) {
        String latStr = geoCoordinates.substring(0, commaIdx).trim();
        String lonStr = geoCoordinates.substring(commaIdx + 1).trim();
        if (latStr.length() == 0 || lonStr.length() == 0) {
          errors.put(Configuration.APP_GEOCOORDINATES, Configuration.APP_GEOCOORDINATES);
        } else {
          try {
            double latitude = Double.parseDouble(latStr);
            double longitude = Double.parseDouble(lonStr);
            if (latitude >= -90 && latitude <= 90 && longitude >= -180 && longitude <= 180) {
              config.setGeoCoordinates(geoCoordinates);
            } else {
              errors.put(Configuration.APP_GEOCOORDINATES, Configuration.APP_GEOCOORDINATES + ".range");
            }
          } catch (NumberFormatException e) {
            errors.put(Configuration.APP_GEOCOORDINATES, Configuration.APP_GEOCOORDINATES + ".format");
          }
        }
      } else {
        errors.put(Configuration.APP_GEOCOORDINATES, Configuration.APP_GEOCOORDINATES);
      }
    }
    return errors;
  }
}
