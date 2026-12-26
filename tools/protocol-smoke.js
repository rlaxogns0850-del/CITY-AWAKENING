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
let uncaughtProtocolParseWarnings = 0;

// The pinned packet parser can throw a specific PartialReadError while decoding
// ArmorTrimMaterial inside SlotComponent on Paper 1.21.1. Recover only this
// known CI-client decoding warning; all other uncaught exceptions stay fatal.
function handleProtocolParserError(reason, source) {
  const error = reason instanceof Error ? reason : new Error(String(reason));
  const stack = String(error.stack || error);
  const isKnownItemComponentDecode =
    error.name === 'PartialReadError' &&
    stack.includes('ArmorTrimMaterial') &&
    stack.includes('SlotComponent');
  if (isKnownItemComponentDecode) {
    uncaughtProtocolParseWarnings++;
    if (uncaughtProtocolParseWarnings <= 8) {
      console.warn(
        'RECOVERED_KNOWN_ITEM_COMPONENT_PARTIAL_READ=' +
        uncaughtProtocolParseWarnings + ' (' + source + '): ' + error.message
      );
    }
    return;
  }
  console.error('Unrecoverable protocol smoke exception (' + source + '):', stack);
  process.exit(1);
}

process.on('uncaughtException', error => handleProtocolParserError(error, 'uncaughtException'));
process.on('unhandledRejection', reason => handleProtocolParserError(reason, 'unhandledRejection'));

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
    let classClickSent = false;
    let classWindowId = null;
    let draftClickSent = false;
    let draftWindowId = null;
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

    client.citySmokeAbilityUseSent = false;
    client.citySmokeMobilityUseSent = false;
    client.citySmokeMobilityCooldownProbe = false;
    client.citySmokeDecodeErrorCount = 0;
    client.citySmokeEnded = false;

    const timer = setTimeout(() => {
      finish(new Error(`Timed out connecting ${username} to ${host}:${port}`));
    }, timeoutMs);

    client.once('login', () => finish());

    client.on('open_window', packet => {
      const rawTitle = packet.windowTitle ?? packet.title ?? packet.window_title ?? '';
      const windowTitle = typeof rawTitle === 'string'
        ? rawTitle
        : JSON.stringify(rawTitle);
      if (windowTitle.includes('CITY 직업 선택')) {
        classWindowId = packet.windowId;
        marker(`bots-class-${index}-opened.ready`, JSON.stringify({ username, windowId: packet.windowId }));
        console.log('BOT_CLASS_SELECTION_WINDOW_OPENED=' + username);
      } else if (windowTitle.includes('CITY 능력 드래프트')) {
        draftWindowId = packet.windowId;
        marker(`bots-ability-draft-${index}-opened.ready`, JSON.stringify({ username, windowId: packet.windowId }));
        console.log('BOT_ABILITY_DRAFT_WINDOW_OPENED=' + username);
      }
    });

    client.on('close_window', packet => {
      if (classWindowId !== null && packet.windowId === classWindowId) {
        marker(`bots-class-${index}-closed.ready`, JSON.stringify({
          username,
          windowId: packet.windowId
        }));
        console.log('BOT_CLASS_SELECTION_WINDOW_CLOSED=' + username);
      }
      if (draftWindowId !== null && packet.windowId === draftWindowId) {
        marker(`bots-draft-${index}-closed.ready`, JSON.stringify({
          username,
          windowId: packet.windowId
        }));
        console.log('BOT_DRAFT_WINDOW_CLOSED=' + username);
      }
      if (index === 1 && classClickSent && classWindowId === packet.windowId) {
        marker('bots-class-click.accepted', JSON.stringify({
          username,
          windowId: packet.windowId
        }));
        console.log('BOT_CLASS_CLICK_ACCEPTED=' + username);
      }
      if (index === 1 && draftClickSent && draftWindowId === packet.windowId) {
        marker('bots-draft-click.accepted', JSON.stringify({
          username,
          windowId: packet.windowId
        }));
        console.log('BOT_DRAFT_CLICK_ACCEPTED=' + username);
      }
    });

    if (index === 1) {
      client.on('window_items', packet => {
        if (!Array.isArray(packet.items)) return;

        if (!classClickSent && classWindowId !== null
            && packet.windowId === classWindowId && packet.items.length >= 17) {
          const selectedItem = packet.items[14];
          if (!selectedItem || selectedItem.itemCount <= 0) {
            console.error('Class selection slot 14 did not contain a role item.');
            return;
          }
          client.write('window_click', {
            windowId: packet.windowId,
            stateId: packet.stateId,
            slot: 14,
            mouseButton: 0,
            mode: 0,
            changedSlots: [{ location: 14, item: { itemCount: 0 } }],
            cursorItem: selectedItem
          });
          classClickSent = true;
          marker('bots-class-click.sent', JSON.stringify({
            username,
            windowId: packet.windowId,
            stateId: packet.stateId,
            slot: 14
          }));
          console.log('BOT_CLASS_CLICK_SENT=' + username);
          return;
        }

        if (draftClickSent || draftWindowId === null
            || packet.windowId !== draftWindowId || packet.items.length < 7) return;
        const selectedItem = packet.items[2];
        if (!selectedItem || selectedItem.itemCount <= 0) {
          console.error('Draft slot 2 did not contain an ability item.');
          return;
        }

        client.write('window_click', {
          windowId: packet.windowId,
          stateId: packet.stateId,
          slot: 2,
          mouseButton: 0,
          mode: 0,
          changedSlots: [{ location: 2, item: { itemCount: 0 } }],
          cursorItem: selectedItem
        });
        draftClickSent = true;
        marker('bots-draft-click.sent', JSON.stringify({
          username,
          windowId: packet.windowId,
          stateId: packet.stateId,
          slot: 2
        }));
        console.log('BOT_DRAFT_CLICK_SENT=' + username);
      });

      client.on('system_chat', packet => {
        const serialized = JSON.stringify(packet);
        if (client.citySmokeAbilityUseSent && serialized.includes('능력 발동:')) {
          marker('bots-ability-used.ready', JSON.stringify({
            username,
            feedback: packet.content
          }));
          console.log('BOT_ACTIVE_ABILITY_SUCCESS=' + username);
        }
        if (client.citySmokeMobilityUseSent && serialized.includes('전방 돌진!')) {
          marker('bots-mobility-used.ready', JSON.stringify({
            username,
            feedback: packet.content
          }));
          console.log('BOT_MOBILITY_DASH_SUCCESS=' + username);
        }
        if (client.citySmokeMobilityCooldownProbe && serialized.includes('기동 재사용 대기:')) {
          marker('bots-mobility-cooldown.ready', JSON.stringify({
            username,
            feedback: packet.content
          }));
          console.log('BOT_MOBILITY_COOLDOWN_CONFIRMED=' + username);
        }
      });
    }

    // Keep a persistent error listener. minecraft-protocol can emit more than one
    // recoverable packet-decode warning while reading 1.21.1 item data components.
    // A one-shot listener would be removed after the first warning; Node then treats
    // the next 'error' event as unhandled and terminates the entire smoke process.
    client.on('error', error => {
      const wrapped = new Error(`Protocol client error for ${username}: ${error.message}`);
      if (!settled) {
        finish(wrapped);
        return;
      }
      client.citySmokeDecodeErrorCount++;
      if (client.citySmokeDecodeErrorCount <= 2) {
        console.warn(`Non-fatal post-login protocol decode warning for ${username}: ${error.message}`);
      }
    });
    client.on('end', reason => {
      if (!settled) {
        finish(new Error(
          `Connection ended before login for ${username}: ${reason || 'unknown'}`
        ));
      } else {
        client.citySmokeEnded = true;
      }
    });
  });
}

async function closeClients() {
  for (const client of clients) {
    try { client.end(); } catch {}
  }
  // Give minecraft-protocol a short grace period to send the disconnect packet,
  // then destroy any socket that remains open so the CI process cannot hang.
  await delay(500);
  for (const client of clients) {
    try {
      const socket = client.socket || client._client?.socket;
      if (socket && !socket.destroyed && typeof socket.destroy === 'function') {
        socket.destroy();
      }
    } catch {}
  }
  await delay(250);
  const decodeWarnings = clients.reduce((total, client) =>
    total + (client.citySmokeDecodeErrorCount || 0), 0);
  console.log('BOT_PROTOCOL_DECODE_WARNINGS=' + decodeWarnings);
  console.log('BOT_UNCAUGHT_PROTOCOL_PARSE_WARNINGS=' + uncaughtProtocolParseWarnings);
  const ended = clients.filter(client => client.citySmokeEnded).length;
  console.log('BOT_CONNECTIONS_CLOSED=' + ended + '/' + clients.length);
}

async function main() {
  try {
    await connectBot(1);
    marker('bots-stage-1.ready', '1');
    console.log('BOT_LOGIN_SUCCESS=1');

    await waitForSignal('connect-second.signal');
    await connectBot(2);
    await delay(1000);
    marker('bots-stage-2.ready', '2');
    console.log('BOT_LOGIN_SUCCESS=2');

    await waitForSignal('use-mobility.signal');
    if (clients.length < 1) throw new Error('The first protocol client is missing.');
    const firstClient = clients[0];
    firstClient.citySmokeMobilityUseSent = true;
    firstClient.write('held_item_slot', { slotId: 2 });
    await delay(250);
    firstClient.write('use_item', {
      hand: 0,
      sequence: 1,
      rotation: { x: 0, y: 0 }
    });
    marker('bots-mobility-use.sent', 'main-hand slot 2');
    console.log('BOT_MOBILITY_DASH_SENT=CityBot01');
    await waitForSignal('bots-mobility-used.ready', 10000);

    // A second immediate click must be rejected by the shared mobility cooldown,
    // even though the player is airborne after the leap.
    firstClient.citySmokeMobilityCooldownProbe = true;
    await delay(250);
    firstClient.write('use_item', {
      hand: 0,
      sequence: 2,
      rotation: { x: 0, y: 0 }
    });
    marker('bots-mobility-cooldown.sent', 'second use rejected while cooldown is active');
    await waitForSignal('bots-mobility-cooldown.ready', 10000);

    await waitForSignal('use-ability.signal');
    firstClient.citySmokeAbilityUseSent = true;
    firstClient.write('held_item_slot', { slotId: 0 });
    await delay(250);
    firstClient.write('use_item', {
      hand: 0,
      sequence: 3,
      rotation: { x: 0, y: 0 }
    });
    marker('bots-ability-use.sent', 'main-hand slot 0');
    console.log('BOT_ACTIVE_ABILITY_SENT=CityBot01');
    await waitForSignal('bots-ability-used.ready', 10000);

    await waitForSignal('connect-rest.signal');
    console.log('BOT_CONNECT_REST_SIGNAL_RECEIVED');
    for (let index = 3; index <= 16; index++) {
      await connectBot(index);
      console.log(`BOT_LOGIN_SUCCESS=${index}`);
      // Spread the handshakes slightly so Paper can finish each login.
      await delay(120);
    }
    if (clients.length !== 16) {
      throw new Error(`Expected sixteen connected clients; got ${clients.length}`);
    }
    await delay(1500);
    marker('bots-stage-16.ready', '16');
    console.log('BOT_LOGIN_SUCCESS=16');

    await waitForSignal('pve-only.signal', 120000);
    for (const client of clients.slice(1)) {
      try { client.end(); } catch {}
    }
    await delay(1500);
    await connectBot(17);
    await connectBot(18);
    await connectBot(19);
    await delay(1000);
    marker('bots-pve-only.ready', 'CityBot01,CityBot17,CityBot18,CityBot19');
    console.log('BOT_PVE_COOP_PARTY_READY=CityBot01,CityBot17,CityBot18,CityBot19');

    await waitForSignal('pve-solo.signal', 120000);
    for (const client of clients.slice(1)) {
      try { client.end(); } catch {}
    }
    await delay(1200);
    marker('bots-pve-solo.ready', 'CityBot01');
    console.log('BOT_PVE_SOLO_READY=CityBot01');

    await waitForSignal('disconnect.signal', 120000);
    marker('bots-disconnect-signal.received', '16');
    console.log('BOT_DISCONNECT_SIGNAL_RECEIVED=16');
    await closeClients();
    marker('bots-disconnected.ready', '16');
    console.log('BOT_DISCONNECTED=16');
    // This smoke helper has completed every assertion. Exit explicitly so lingering
    // protocol-parser timers cannot hold the GitHub Actions job open.
    process.exit(0);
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
