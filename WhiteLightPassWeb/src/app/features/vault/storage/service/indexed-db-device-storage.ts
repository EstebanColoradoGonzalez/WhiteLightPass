import { Injectable } from '@angular/core';

import { ErrorCode } from '../../../../shared/result/error-code';
import { ERROR_DETAILS } from '../../../../shared/result/error-messages';
import { Failure, Result, failure, success } from '../../../../shared/result/result';
import { DeviceData } from '../model/device-data';
import { readDeviceDataFormat, writeDeviceDataFormat } from './device-data-format';
import { DeviceStorage } from './device-storage';

const DATABASE = 'WhiteLightPass';
const DATABASE_VERSION = 1;
const STORE = 'files';
const VAULT_KEY = 'vault';
const DEVICE_KEY = 'device';

/** Keeps the copy and the device data in IndexedDB. */
@Injectable({ providedIn: 'root' })
export class IndexedDbDeviceStorage implements DeviceStorage {
  async hasVaultCopy(): Promise<Result<boolean>> {
    try {
      return success((await run('readonly', (store) => store.count(VAULT_KEY))) > 0);
    } catch {
      return copyNotReadable();
    }
  }

  async readVaultCopy(): Promise<Result<Uint8Array>> {
    try {
      const copy: unknown = await run('readonly', (store) => store.get(VAULT_KEY));
      return copy instanceof Uint8Array ? success(copy) : copyNotReadable();
    } catch {
      return copyNotReadable();
    }
  }

  writeVaultCopy(copy: Uint8Array): Promise<Result<void>> {
    return save((store) => store.put(copy, VAULT_KEY));
  }

  async readDeviceData(): Promise<DeviceData | null> {
    try {
      return readDeviceDataFormat(await run('readonly', (store) => store.get(DEVICE_KEY)));
    } catch {
      return null;
    }
  }

  writeDeviceData(data: DeviceData): Promise<Result<void>> {
    return save((store) => store.put(writeDeviceDataFormat(data), DEVICE_KEY));
  }

  deleteDeviceData(): Promise<Result<void>> {
    return save((store) => store.delete(DEVICE_KEY));
  }
}

async function save(action: (store: IDBObjectStore) => IDBRequest): Promise<Result<void>> {
  try {
    await run('readwrite', action);
    return success(undefined);
  } catch {
    return failure(ErrorCode.NotSaved);
  }
}

/** RNF-10: it is done when the transaction is complete, not when the request is. */
async function run<T>(
  mode: IDBTransactionMode,
  action: (store: IDBObjectStore) => IDBRequest<T>,
): Promise<T> {
  const database = await openDatabase();
  try {
    return await new Promise<T>((resolve, reject) => {
      const transaction = database.transaction(STORE, mode, { durability: 'strict' });
      const request = action(transaction.objectStore(STORE));
      transaction.oncomplete = () => resolve(request.result);
      // Also after an error, such as the lack of space.
      transaction.onabort = () => reject(transaction.error ?? new Error('Aborted'));
    });
  } finally {
    database.close();
  }
}

function openDatabase(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open(DATABASE, DATABASE_VERSION);
    request.onupgradeneeded = () => request.result.createObjectStore(STORE);
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error ?? new Error('Not opened'));
  });
}

function copyNotReadable(): Failure {
  return failure(ErrorCode.StateNotAllowed, ERROR_DETAILS.copyNotReadable);
}
