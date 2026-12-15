/**
 * Vercel Serverless entrypoint for the Project Management API.
 *
 * Mirrors src/main.ts (CORS from FRONTEND_URL, then configureApp: helmet, global
 * prefix api/v1, validation pipe, swagger when enabled) but skips `listen()` — Vercel drives the Express instance per
 * request instead.
 *
 * The real-time notification gateway degrades gracefully in this environment:
 * socket.io cannot hold long-lived connections on serverless, so the frontend's
 * socket client logs a connect_error and the app continues over REST polling.
 */
const express = require('express');
const { NestFactory } = require('@nestjs/core');
const { ExpressAdapter } = require('@nestjs/platform-express');
const { AppModule } = require('../dist/app.module');
const { configureApp } = require('../dist/common/configure-app');
const { trustProxyHops } = require('../dist/common/trust-proxy');

let appPromise = null;

async function getApp() {
  if (!appPromise) {
    appPromise = (async () => {
      const server = express();
      server.set('trust proxy', trustProxyHops(process.env.TRUST_PROXY_HOPS ?? '1'));
      const app = await NestFactory.create(AppModule, new ExpressAdapter(server));

      app.enableCors({
        origin: process.env.FRONTEND_URL || 'http://localhost:3000',
        credentials: true,
      });

      configureApp(app);
      await app.init();

      return app;
    })().catch((error) => {
      appPromise = null;
      throw error;
    });
  }
  return appPromise;
}

module.exports = async (req, res) => {
  try {
    const app = await getApp();
    const instance = app.getHttpAdapter().getInstance();
    return instance(req, res);
  } catch (error) {
    console.error('Serverless handler failed:', error);
    res.statusCode = 500;
    res.end(JSON.stringify({ message: 'Internal server error' }));
  }
};
