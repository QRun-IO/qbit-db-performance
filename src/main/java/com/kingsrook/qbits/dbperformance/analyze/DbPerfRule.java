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


import java.util.List;
import java.util.Set;
import com.kingsrook.qbits.dbperformance.provider.StatsFeature;


/*******************************************************************************
 ** A suggestion reads collected evidence only; it never probes the monitored DB.
 *******************************************************************************/
public interface DbPerfRule
{
   /*******************************************************************************
    ** Seeded rule identity.
    *******************************************************************************/
   String code();


   /*******************************************************************************
    ** Evaluate the configured thresholds against stored observations.
    *******************************************************************************/
   List<FindingDraft> evaluate(RuleContext ctx) throws Exception;



   /*******************************************************************************
    ** Statistics areas the evidence comes from. A rule is skipped (neither
    ** evaluated nor reconciled) when the backend's provider cannot supply them.
    *******************************************************************************/
   default Set<StatsFeature> requires()
   {
      return (Set.of());
   }
}
