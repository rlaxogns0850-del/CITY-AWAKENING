#!/usr/bin/env node
'use strict';

const fs = require('node:fs');
const path = require('node:path');
const minecraft = require('minecraft-protocol');

const controlDirectory = path.resolve(process.argv[2] || 'smoke');
const host = process.env.CITY_SMOKE_HOST || '127.0.0.1';
const port = Number(process.env.CITY_SMOKE_PORT || 25565);
const timeoutMs = Number(process.env.CITY_SMOKE_CONNECT_TIMEOUT_MS || 30000);
const clients = [];

function marker(name, value = '') {
  fs.writeFileSync(path.join(controlDirectory, name), value, 'utf8');
}

function delay(ms) {
  return new Promise(resolve => setTimeout(resolve, ms));
}

async function waitForSignal(name, timeoutMs = 90000) {
  const signal = path.join(controlDirectory, name);
  const started = Date.now();
  while (!fs.existsSync(signal)) {
    if (Date.now() - started > timeoutMs) {
      throw new Error(`Timed out waiting for smoke signal: ${name}`);
    }
    await delay(100);
  }
}

function connectBot(index) {
  const username = `CityBot${String(index).padStart(2, '0')}`;
  return new Promise((resolve, reject) => {
    let settled = false;
    const client = minecraft.createClient({
      host,
      port,
      username,
      auth: 'offline',
      version: '1.21.1'
    });

    const finish = error => {
      if (settled) return;
      settled = true;
      clearTimeout(timer);
      if (error) {
        try { client.end(); } catch {}
        reject(error);
      } else {
        clients.push(client);
        resolve(client);
      }
    };

    const timer = setTimeout(() => {
      finish(new Error(`Timed out connecting ${username} to ${host}:${port}`));
    }, timeoutMs);

    client.once('login', () => finish());
    client.once('error', error => finish(
      new Error(`Protocol login failed for ${username}: ${error.message}`)
    ));
    client.once('end', reason => {
      if (!settled) finish(new Error(
        `Connection ended before login for ${username}: ${reason || 'unknown'}`
      ));
    });
  });
}

async function closeClients() {
  for (const client of clients) {
    try { client.end(); } catch {}
  }
  await delay(300);
}

async function main() {
  try {
    await connectBot(1);
    marker('bots-stage-1.ready', '1');
    console.log('BOT_LOGIN_SUCCESS=1');

    await waitForSignal('connect-rest.signal');

    for (let index = 2; index <= 16; index++) {
      await connectBot(index);
      // Spread the handshakes slightly so the server can finish each login
      // before the next bot adds another connection to the accept queue.
      await delay(120);
    }
    if (clients.length !== 16) {
      throw new Error(`Expected sixteen connected clients; got ${clients.length}`);
    }
    await delay(1500);
    marker('bots-stage-16.ready', '16');
    console.log('BOT_LOGIN_SUCCESS=16');

    await waitForSignal('disconnect.signal', 120000);
    await closeClients();
    marker('bots-disconnected.ready', '16');
    console.log('BOT_DISCONNECTED=16');
  } catch (error) {
    console.error(error.stack || error);
    await closeClients();
    process.exitCode = 1;
  }
}

process.once('SIGTERM', async () => {
  await closeClients();
  process.exit(0);
});
process.once('SIGINT', async () => {
  await closeClients();
  process.exit(0);
});

main();
