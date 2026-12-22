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


import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;


/*******************************************************************************
 ** Human-readable numbers: grouping, K/M/B suffixes, one-decimal percentages and
 ** no scientific notation.
 *******************************************************************************/
class NumberTextTest
{
   /*******************************************************************************
    ** Small values group, large ones take a suffix; the prod value that read as
    ** 1.77403392E7 now reads 17.7M.
    *******************************************************************************/
   @Test
   void numbers()
   {
      assertThat(NumberText.number(0)).isEqualTo("0");
      assertThat(NumberText.number(2.25)).isEqualTo("2.3");
      assertThat(NumberText.number(999)).isEqualTo("999");
      assertThat(NumberText.number(12_345)).isEqualTo("12,345");
      assertThat(NumberText.number(99_999.9)).isEqualTo("99,999.9");
      assertThat(NumberText.number(100_000)).isEqualTo("100K");
      assertThat(NumberText.number(123_456)).isEqualTo("123.5K");
      assertThat(NumberText.number(999_999)).isEqualTo("1M");
      assertThat(NumberText.number(1.77403392E7)).isEqualTo("17.7M");
      assertThat(NumberText.number(2_500_000_000L)).isEqualTo("2.5B");
      assertThat(NumberText.number(-1.5E6)).isEqualTo("-1.5M");
      assertThat(NumberText.number(-0.04)).isEqualTo("0");
      assertThat(NumberText.number(Double.NaN)).isEqualTo("n/a");
      assertThat(NumberText.number(Double.POSITIVE_INFINITY)).isEqualTo("n/a");
   }


   /*******************************************************************************
    ** Percentages always carry exactly one decimal.
    *******************************************************************************/
   @Test
   void percentsAndSizes()
   {
      assertThat(NumberText.percent(100)).isEqualTo("100.0%");
      assertThat(NumberText.percent(30.25)).isEqualTo("30.3%");
      assertThat(NumberText.percent(0.04)).isEqualTo("0.0%");
      assertThat(NumberText.percent(Double.NaN)).isEqualTo("n/a");
      assertThat(NumberText.megabytes(2)).isEqualTo("2.0 MB");
      assertThat(NumberText.megabytes(12_345.678)).isEqualTo("12,345.7 MB");
      assertThat(NumberText.megabytes(Double.NaN)).isEqualTo("n/a");
   }


   /*******************************************************************************
    ** Evidence cells: any number is humanized, text passes through.
    *******************************************************************************/
   @Test
   void evidenceCells()
   {
      assertThat(NumberText.text(1.77403392E7)).isEqualTo("17.7M");
      assertThat(NumberText.text(1234567L)).isEqualTo("1.2M");
      assertThat(NumberText.text(42)).isEqualTo("42");
      assertThat(NumberText.text(new BigDecimal("1234.56"))).isEqualTo("1,234.6");
      assertThat(NumberText.text("status, customer_id")).isEqualTo("status, customer_id");
      assertThat(NumberText.text(null)).isEqualTo("null");
   }
}
