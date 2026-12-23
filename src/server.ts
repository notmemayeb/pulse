import { buildApp } from './app.ts';
import { config } from './config.ts';

const app = buildApp();

for (const signal of ['SIGINT', 'SIGTERM'] as const) {
  process.once(signal, async () => {
    app.log.info({ signal }, 'shutting down');
    await app.close();
  });
}

await app.listen({ port: config.PORT, host: '0.0.0.0' });
