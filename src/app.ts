import Fastify from 'fastify';
import { config } from './config.ts';

export function buildApp() {
  const app = Fastify({ logger: { level: config.LOG_LEVEL } });

  app.get('/health', async () => ({ status: 'ok' }));

  return app;
}
