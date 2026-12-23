import { eq } from 'drizzle-orm';
import type { NodePgDatabase } from 'drizzle-orm/node-postgres';
import type { FastifyPluginAsyncZod } from 'fastify-type-provider-zod';
import { z } from 'zod';
import { httpMethod, monitors } from '../db/schema.ts';

// Omitted optional fields get their defaults from the database.
const CreateMonitor = z.object({
  name: z.string().trim().min(1).max(100),
  url: z.url({ protocol: /^https?$/ }),
  method: z.enum(httpMethod.enumValues).optional(),
  expectedStatus: z.int().min(100).max(599).optional(),
  intervalSec: z.int().min(10).max(86_400).optional(),
  timeoutMs: z.int().min(100).max(30_000).optional(),
});

const UpdateMonitor = CreateMonitor.partial().refine((body) => Object.keys(body).length > 0, {
  message: 'At least one field is required',
});

const Monitor = z.object({
  id: z.uuid(),
  name: z.string(),
  url: z.string(),
  method: z.enum(httpMethod.enumValues),
  expectedStatus: z.int(),
  intervalSec: z.int(),
  timeoutMs: z.int(),
  createdAt: z.date(),
});

const Params = z.object({ id: z.uuid() });

function notFound(): never {
  throw Object.assign(new Error('Monitor not found'), { statusCode: 404 });
}

export const monitorRoutes: FastifyPluginAsyncZod<{ db: NodePgDatabase }> = async (app, { db }) => {
  app.post('/monitors', { schema: { body: CreateMonitor, response: { 201: Monitor } } }, async (req, reply) => {
    const [row] = await db.insert(monitors).values(req.body).returning();
    return reply.code(201).send(row);
  });

  app.get('/monitors', { schema: { response: { 200: z.array(Monitor) } } }, async () => {
    return db.select().from(monitors).orderBy(monitors.id);
  });

  app.get('/monitors/:id', { schema: { params: Params, response: { 200: Monitor } } }, async (req) => {
    const [row] = await db.select().from(monitors).where(eq(monitors.id, req.params.id));
    return row ?? notFound();
  });

  app.patch(
    '/monitors/:id',
    { schema: { params: Params, body: UpdateMonitor, response: { 200: Monitor } } },
    async (req) => {
      const [row] = await db.update(monitors).set(req.body).where(eq(monitors.id, req.params.id)).returning();
      return row ?? notFound();
    },
  );

  app.delete('/monitors/:id', { schema: { params: Params } }, async (req, reply) => {
    const [row] = await db.delete(monitors).where(eq(monitors.id, req.params.id)).returning({ id: monitors.id });
    if (!row) notFound();
    return reply.code(204).send();
  });
};
