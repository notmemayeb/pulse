import { sql } from 'drizzle-orm';
import { check, integer, pgEnum, pgTable, text, timestamp, uuid } from 'drizzle-orm/pg-core';

export const httpMethod = pgEnum('http_method', ['GET', 'HEAD']);

export const monitors = pgTable(
  'monitors',
  {
    id: uuid().primaryKey().default(sql`uuidv7()`),
    name: text().notNull(),
    url: text().notNull(),
    method: httpMethod().notNull().default('GET'),
    expectedStatus: integer('expected_status').notNull().default(200),
    intervalSec: integer('interval_sec').notNull().default(60),
    timeoutMs: integer('timeout_ms').notNull().default(5000),
    createdAt: timestamp('created_at', { withTimezone: true }).notNull().defaultNow(),
  },
  (t) => [
    check('expected_status_range', sql`${t.expectedStatus} between 100 and 599`),
    check('interval_sec_min', sql`${t.intervalSec} >= 10`),
    check('timeout_ms_range', sql`${t.timeoutMs} between 100 and 30000`),
  ],
);
