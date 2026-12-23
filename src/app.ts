import { drizzle } from 'drizzle-orm/node-postgres';
import Fastify from 'fastify';
import { serializerCompiler, validatorCompiler } from 'fastify-type-provider-zod';
import { config } from './config.ts';
import { monitorRoutes } from './routes/monitors.ts';

export function buildApp() {
  const app = Fastify({ logger: { level: config.LOG_LEVEL } });
  app.setValidatorCompiler(validatorCompiler);
  app.setSerializerCompiler(serializerCompiler);

  const db = drizzle(config.DATABASE_URL);
  app.addHook('onClose', () => db.$client.end());

  app.get('/health', async () => ({ status: 'ok' }));
  app.register(monitorRoutes, { db });

  return app;
}
