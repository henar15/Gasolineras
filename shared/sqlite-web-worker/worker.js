/**
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/*
 * Modified by GasolinerasKMP (2026-10-23) from the androidx test worker
 * (frameworks/support, sqlite/sqlite-web-worker-test/web-worker/worker.js):
 * - Databases live in OPFS through the "opfs-sahpool" VFS (OpfsSAHPoolDb) instead of the "opfs" VFS (OpfsDb):
 *   opfs-sahpool needs no SharedArrayBuffer, so the page does not need the COOP/COEP headers.
 * - Initialisation waits for both the WASM module and the VFS. If either fails (for example, a browser without
 *   OPFS), every request, queued or later, is answered with a clear error instead of hanging.
 *
 * Message protocol: see the KDoc of androidx.sqlite.driver.web.WebWorkerSQLiteDriver (open, prepare, step, close).
 */

import sqlite3InitModule from '@sqlite.org/sqlite-wasm';

let sqlite3 = null;
// The opfs-sahpool utility; it holds the OpfsSAHPoolDb constructor.
let poolUtil = null;
// Set when the module or the OPFS VFS could not start; every request is then answered with it.
let initError = null;

// Maps to track active database connections and prepared statements by their unique IDs.
const databases = new Map(); // stores databaseId -> SQLiteDbObject
const statements = new Map(); // stores statementId -> SQLiteStatementObject

// Counters to generate unique IDs for new database connections and statements.
let nextDatabaseId = 0;
let nextStatementId = 0;

function openRequest(id, requestData) {
    try {
        const newDatabaseId = nextDatabaseId++;
        const newDatabase = new poolUtil.OpfsSAHPoolDb(requestData.fileName);
        databases.set(newDatabaseId, newDatabase);
        postMessage({'id': id, data: {'databaseId': newDatabaseId}});
    } catch (error) {
        postMessage({'id': id, error: error.message});
    }
}

function prepareRequest(id, requestData) {
    try {
        const newStatementId = nextStatementId++;
        const resultData = {
            'statementId': newStatementId,
            'parameterCount': 0,
            'columnNames': []
        };
        const database = databases.get(requestData.databaseId);
        if (!database) {
            postMessage({'id': id, error: "Invalid database ID: " + requestData.databaseId});
            return;
        }
        const statement = database.prepare(requestData.sql);
        statements.set(newStatementId, statement);
        resultData.parameterCount = sqlite3.capi.sqlite3_bind_parameter_count(statement);
        for (let i = 0; i < statement.columnCount; i++) {
            resultData.columnNames.push(sqlite3.capi.sqlite3_column_name(statement, i));
        }
        postMessage({'id': id, data: resultData});
    } catch (error) {
        postMessage({'id': id, error: error.message});
    }
}

function stepRequest(id, requestData) {
    const statement = statements.get(requestData.statementId);
    if (!statement) {
        postMessage({'id': id, error: "Invalid statement ID: " + requestData.statementId});
        return;
    }
    try {
        const resultData = {
            'rows': [],
            'columnTypes': []
        };
        statement.reset();
        statement.clearBindings();
        for (let i = 0; i < requestData.bindings.length; i++) {
            statement.bind(i + 1, requestData.bindings[i]);
        }
        while (statement.step()) {
            if (!resultData.columnTypes.length) {
                for (let i = 0; i < statement.columnCount; i++) {
                    resultData.columnTypes.push(sqlite3.capi.sqlite3_column_type(statement, i));
                }
            }
            resultData.rows.push(statement.get([]));
        }
        postMessage({'id': id, data: resultData});
    } catch (error) {
        postMessage({'id': id, error: error.message});
    }
}

function closeRequest(id, requestData) {
    if (requestData.statementId !== undefined && requestData.statementId != null) {
        const statement = statements.get(requestData.statementId);
        if (!statement) {
            postMessage({'id': id, error: "Invalid statement ID: " + requestData.statementId});
            return;
        }
        try {
            statement.finalize();
            statements.delete(requestData.statementId);
        } catch (error) {
            postMessage({'id': id, error: error.message});
        }
    }

    if (requestData.databaseId !== undefined && requestData.databaseId != null) {
        const database = databases.get(requestData.databaseId);
        if (!database) {
            postMessage({'id': id, error: "Invalid database ID: " + requestData.databaseId});
            return;
        }
        try {
            database.close();
            databases.delete(requestData.databaseId);
        } catch (error) {
            postMessage({'id': id, error: error.message});
        }
    }
}

// A map that links command names (strings) to their respective handler functions.
const commandMap = {
    'open': openRequest,
    'prepare': prepareRequest,
    'step': stepRequest,
    'close': closeRequest,
};

function handleMessage(e) {
    const requestMsg = e.data;
    if (initError) {
        postMessage({'id': requestMsg.id, 'error': initError});
        return;
    }
    if (!Object.hasOwn(requestMsg, 'data') && requestMsg.data == null) {
        postMessage(
            {'id': requestMsg.id, 'error': "Invalid request, missing 'data'."}
        );
        return;
    }
    if (!Object.hasOwn(requestMsg.data, 'cmd') && requestMsg.data.cmd == null) {
        postMessage(
            {'id': requestMsg.id, 'error': "Invalid request, missing 'cmd'."}
        );
        return;
    }
    const command = requestMsg.data.cmd;
    const requestHandler = commandMap[command];
    if (requestHandler) {
        requestHandler(requestMsg.id, requestMsg.data);
    } else {
        postMessage(
            {'id': requestMsg.id, 'error': "Invalid request, unknown command: '" + command + "'."}
        );
    }
}

let ready = false;
const messageQueue = [];
onmessage = (e) => {
    if (!ready) {
        messageQueue.push(e);
    } else {
        handleMessage(e);
    }
};

async function initialize() {
    try {
        sqlite3 = await sqlite3InitModule();
    } catch (error) {
        initError = "SQLite WASM could not start: " + (error && error.message ? error.message : error);
        return;
    }
    if (!globalThis.navigator || !navigator.storage || !navigator.storage.getDirectory) {
        initError = "SQLite storage unavailable: this browser has no Origin Private File System (OPFS).";
        return;
    }
    try {
        poolUtil = await sqlite3.installOpfsSAHPoolVfs({});
    } catch (error) {
        initError = "SQLite storage unavailable: the OPFS VFS (opfs-sahpool) could not start: "
            + (error && error.message ? error.message : error);
    }
}

initialize().finally(() => {
    ready = true;
    while (messageQueue.length > 0) {
        handleMessage(messageQueue.shift());
    }
});
