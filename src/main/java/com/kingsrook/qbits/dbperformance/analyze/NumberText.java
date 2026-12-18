/*
 * Copyright (c) 2021-2026 Kingsrook, LLC
 * SPDX-License-Identifier: Apache-2.0
 */

/*
 * QQQ - Low-code Application Framework for Engineers.
 * Copyright (C) 2021-2026.  Kingsrook, LLC
 * 651 N Broad St Ste 205 # 6917 | Middletown DE 19709 | United States
 * contact@kingsrook.com
 * https://github.com/Kingsrook/
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.kingsrook.qbits.dbperformance.analyze;


import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;


/*******************************************************************************
 ** Human-readable numbers for finding summaries and evidence. Counts never use
 ** scientific notation: small values are grouped ("12,345"), large values get a
 ** K, M or B suffix ("17.7M"). Percentages always carry one decimal ("100.0%").
 *******************************************************************************/
public final class NumberText
{
   private static final double SUFFIX_FROM = 100_000;
   private static final String NOT_AVAILABLE = "n/a";



   /*******************************************************************************
    ** Utility class.
    *******************************************************************************/
   private NumberText()
   {
   }



   /*******************************************************************************
    ** Format a count or measurement: grouping up to 99,999.9, then K/M/B with one
    ** decimal. Fractions keep at most one decimal; whole values keep none.
    *******************************************************************************/
   public static String number(double value)
   {
      if(Double.isNaN(value) || Double.isInfinite(value))
      {
         return (NOT_AVAILABLE);
      }
      double magnitude = Math.abs(value);
      if(magnitude < SUFFIX_FROM)
      {
         return (grouped(value, "#,##0.#"));
      }
      String suffix = "K";
      double scaled = value / 1_000;
      if(magnitude >= 999_950_000)
      {
         suffix = "B";
         scaled = value / 1_000_000_000;
      }
      else if(magnitude >= 999_950)
      {
         suffix = "M";
         scaled = value / 1_000_000;
      }
      return (grouped(scaled, "#,##0.#") + suffix);
   }



   /*******************************************************************************
    ** Format a percentage already expressed in percent units, to one decimal.
    *******************************************************************************/
   public static String percent(double value)
   {
      if(Double.isNaN(value) || Double.isInfinite(value))
      {
         return (NOT_AVAILABLE);
      }
      return (grouped(value, "#,##0.0") + "%");
   }



   /*******************************************************************************
    ** Format a size already expressed in megabytes, grouping from 1,000 MB.
    *******************************************************************************/
   public static String megabytes(double value)
   {
      if(Double.isNaN(value) || Double.isInfinite(value))
      {
         return (NOT_AVAILABLE);
      }
      return (grouped(value, "#,##0.0") + " MB");
   }



   /*******************************************************************************
    ** Format any evidence cell. Any number uses {@link #number(double)};
    ** everything else is its plain text.
    *******************************************************************************/
   public static String text(Object value)
   {
      if(value instanceof Number number)
      {
         return (number(number.doubleValue()));
      }
      return (String.valueOf(value));
   }



   /*******************************************************************************
    ** Round half up with a fixed Latin grouping style, independent of the JVM
    ** locale so that findings read the same on every host.
    *******************************************************************************/
   private static String grouped(double value, String pattern)
   {
      DecimalFormat format = new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.ROOT));
      format.setRoundingMode(RoundingMode.HALF_UP);
      format.setGroupingSize(3);
      String result = format.format(value);
      return (result.equals("-0") || result.equals("-0.0") ? result.substring(1) : result);
   }
}
