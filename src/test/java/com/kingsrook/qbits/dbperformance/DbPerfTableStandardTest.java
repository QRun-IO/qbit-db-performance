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

package com.kingsrook.qbits.dbperformance;


import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.kingsrook.qbits.dbperformance.collect.DbPerfStore;
import com.kingsrook.qbits.dbperformance.metadata.DbPerfMetaData;
import com.kingsrook.qqq.backend.core.model.actions.tables.query.QQueryFilter;
import com.kingsrook.qqq.backend.core.model.data.QRecord;
import com.kingsrook.qqq.backend.core.model.metadata.QInstance;
import com.kingsrook.qqq.backend.core.model.metadata.fields.DynamicDefaultValueBehavior;
import com.kingsrook.qqq.backend.core.model.metadata.fields.QFieldMetaData;
import com.kingsrook.qqq.backend.core.model.metadata.fields.QFieldType;
import com.kingsrook.qqq.backend.core.model.metadata.tables.QTableMetaData;
import com.kingsrook.qqq.backend.module.rdbms.model.metadata.RDBMSBackendMetaData;
import liquibase.Liquibase;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;


/*******************************************************************************
 ** Every table has createDate and modifyDate, declared, shipped and written.
 *******************************************************************************/
class DbPerfTableStandardTest
{
   /*******************************************************************************
    ** Every declared table has both dates, typed and maintained by QQQ.
    *******************************************************************************/
   @Test
   void everyTableDeclaresBothDates() throws Exception
   {
      QInstance instance = DbPerfTestSupport.instance();
      assertThat(instance.getTables()).hasSize(DbPerfMetaData.TABLES.size());
      for(QTableMetaData table : instance.getTables().values())
      {
         assertDate(table, "createDate", DynamicDefaultValueBehavior.CREATE_DATE);
         assertDate(table, "modifyDate", DynamicDefaultValueBehavior.MODIFY_DATE);
      }
   }



   /*******************************************************************************
    ** One field of the standard.
    *******************************************************************************/
   private void assertDate(QTableMetaData table, String name, DynamicDefaultValueBehavior behavior)
   {
      QFieldMetaData field = table.getFields().get(name);
      assertThat(field).as(table.getName() + "." + name).isNotNull();
      assertThat(field.getType()).as(table.getName() + "." + name).isEqualTo(QFieldType.DATE_TIME);
      assertThat(field.getIsEditable()).as(table.getName() + "." + name).isFalse();
      assertThat(field.getBehaviors()).as(table.getName() + "." + name).contains(behavior);
   }



   /*******************************************************************************
    ** The shipped changelog creates both columns on every table.
    *******************************************************************************/
   @Test
   void changelogCreatesBothColumns() throws Exception
   {
      QInstance instance = DbPerfTestSupport.instance();
      RDBMSBackendMetaData backend = (RDBMSBackendMetaData) instance.getBackends().values().iterator().next();
      try(Connection connection = DriverManager.getConnection(backend.getJdbcUrl(), "sa", ""); Statement statement = connection.createStatement())
      {
         for(String table : DbPerfMetaData.TABLES)
         {
            for(String column : List.of("create_date", "modify_date"))
            {
               try(java.sql.PreparedStatement ps = connection.prepareStatement("SELECT count(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE LOWER(TABLE_NAME) = ? AND LOWER(COLUMN_NAME) = ?"))
               {
                  ps.setString(1, table);
                  ps.setString(2, column);
                  try(ResultSet rows = ps.executeQuery())
                  {
                     rows.next();
                     assertThat(rows.getInt(1)).as(table + "." + column).isEqualTo(1);
                  }
               }
            }
         }

         /////////////////////////////////////////////////////////////////////
         // a row written by a release that does not know the columns still //
         // gets both                                                       //
         /////////////////////////////////////////////////////////////////////
         statement.executeUpdate("INSERT INTO db_perf_attribution (unit_name) VALUES ('older release')");
         try(ResultSet rows = statement.executeQuery("SELECT create_date, modify_date FROM db_perf_attribution WHERE unit_name = 'older release'"))
         {
            rows.next();
            assertThat(rows.getTimestamp(1)).isNotNull();
            assertThat(rows.getTimestamp(2)).isNotNull();
         }
      }
   }



   /*******************************************************************************
    ** Rows written through the QBit's store (QQQ actions) get createDate on insert
    ** and a later modifyDate on update.
    *******************************************************************************/
   @Test
   void storeWritesMaintainBothDates() throws Exception
   {
      DbPerfTestSupport.instance();
      DbPerfStore.insert("db_perf_attribution", List.of(new QRecord().withValue("unitName", "example")));
      QRecord inserted = DbPerfStore.query("db_perf_attribution", new QQueryFilter()).getFirst();
      Instant created = inserted.getValueInstant("createDate");
      assertThat(created).isNotNull();
      assertThat(inserted.getValueInstant("modifyDate")).isNotNull();
      Thread.sleep(50);
      DbPerfStore.update("db_perf_attribution", List.of(new QRecord().withValue("id", inserted.getValue("id")).withValue("unitName", "changed")));
      QRecord updated = DbPerfStore.query("db_perf_attribution", new QQueryFilter()).getFirst();
      assertThat(updated.getValueInstant("createDate")).isEqualTo(created);
      assertThat(updated.getValueInstant("modifyDate")).isAfter(inserted.getValueInstant("modifyDate"));
   }



   /*******************************************************************************
    ** Upgrading from the previous changelog fills the new columns on existing rows.
    *******************************************************************************/
   @Test
   void upgradeFillsExistingRows() throws Exception
   {
      String name = "dbperf" + UUID.randomUUID().toString().replace("-", "");
      String url = "jdbc:h2:mem:" + name + ";CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1;MODE=PostgreSQL";
      try(Connection connection = DriverManager.getConnection(url, "sa", "");
         Liquibase liquibase = new Liquibase(DbPerfMetaData.CHANGELOG, new ClassLoaderResourceAccessor(), DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection)));
         Statement statement = connection.createStatement())
      {
         liquibase.update(34, "");
         statement.executeUpdate("INSERT INTO db_perf_snapshot (backend_name, captured_at) VALUES ('b', TIMESTAMP '2026-01-02 03:04:05')");
         statement.executeUpdate("INSERT INTO db_perf_query_snapshot (captured_at) VALUES (TIMESTAMP '2026-01-02 03:04:05')");
         statement.executeUpdate("INSERT INTO db_perf_attribution (unit_name) VALUES ('x')");
         statement.executeUpdate("INSERT INTO db_perf_statement (backend_name, first_seen_at) VALUES ('b', TIMESTAMP '2026-02-03 04:05:06')");
         liquibase.update("");
         assertThat(timestamps(statement, "db_perf_snapshot")).containsExactly("2026-01-02 03:04:05", "2026-01-02 03:04:05");
         assertThat(timestamps(statement, "db_perf_query_snapshot")).containsExactly("2026-01-02 03:04:05", "2026-01-02 03:04:05");
         assertThat(timestamps(statement, "db_perf_statement")).containsExactly("2026-02-03 04:05:06", "2026-02-03 04:05:06");
         assertThat(timestamps(statement, "db_perf_attribution")).doesNotContainNull();
         try(ResultSet rows = statement.executeQuery("SELECT count(*) FROM db_perf_rule WHERE create_date IS NULL OR modify_date IS NULL"))
         {
            rows.next();
            assertThat(rows.getInt(1)).isZero();
         }
      }
   }



   /*******************************************************************************
    ** The two dates of the only row of a table, as text.
    *******************************************************************************/
   private List<String> timestamps(Statement statement, String table) throws Exception
   {
      String query = switch(table)
      {
         case "db_perf_snapshot" -> "SELECT create_date, modify_date FROM db_perf_snapshot";
         case "db_perf_query_snapshot" -> "SELECT create_date, modify_date FROM db_perf_query_snapshot";
         case "db_perf_statement" -> "SELECT create_date, modify_date FROM db_perf_statement";
         case "db_perf_attribution" -> "SELECT create_date, modify_date FROM db_perf_attribution";
         default -> throw (new IllegalArgumentException("Unknown table: " + table));
      };
      try(ResultSet rows = statement.executeQuery(query))
      {
         assertThat(rows.next()).isTrue();
         return (List.of(rows.getTimestamp(1).toString().substring(0, 19), rows.getTimestamp(2).toString().substring(0, 19)));
      }
   }
}
