import { ACCESS_STATES } from '../../../../shared/state/access-state';
import { CONNECTION_STATES } from '../../../../shared/state/connection-state';
import { DeviceData } from '../model/device-data';

const LOCK_MINUTES_RANGE = [1, 30] as const;
const CLEAR_SECONDS_RANGE = [10, 60] as const;
const PROTECTION_NUMBER_RANGE = [0, 0xffff_ffff] as const;
const UUID = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/;

/** The device data as JSON. Names and values are those of EST-42. */
export function writeDeviceDataFormat(data: DeviceData): string {
  return JSON.stringify({
    // An open vault is saved as locked: after a sudden end, it is (domain model, 2.5).
    accessState: data.accessState === 'OPEN' ? 'LOCKED' : data.accessState,
    connectionState: data.connectionState,
    lockMinutes: data.lockMinutes,
    clearSeconds: data.clearSeconds,
    hasClipboardToClear: data.hasClipboardToClear,
    confirmedProtectionId: data.confirmedProtectionId,
    confirmedProtectionNumber: data.confirmedProtectionNumber,
    unadoptedProtectionNumber: data.unadoptedProtectionNumber,
    pendingChangeIds: data.pendingChangeIds,
  });
}

/** Reads the data, or answers null if they are not understood. */
export function readDeviceDataFormat(saved: unknown): DeviceData | null {
  const data = parse(saved);
  return isDeviceData(data) ? data : null;
}

function parse(saved: unknown): unknown {
  if (typeof saved !== 'string') return null;
  try {
    return JSON.parse(saved);
  } catch {
    return null;
  }
}

function isDeviceData(value: unknown): value is DeviceData {
  if (typeof value !== 'object' || value === null) return false;
  const data = value as Record<keyof DeviceData, unknown>;
  return (
    isOneOf(data.accessState, ACCESS_STATES) &&
    isOneOf(data.connectionState, CONNECTION_STATES) &&
    isWithin(data.lockMinutes, LOCK_MINUTES_RANGE) &&
    isWithin(data.clearSeconds, CLEAR_SECONDS_RANGE) &&
    typeof data.hasClipboardToClear === 'boolean' &&
    (data.confirmedProtectionId === null || isUuid(data.confirmedProtectionId)) &&
    isOptionalProtectionNumber(data.confirmedProtectionNumber) &&
    isOptionalProtectionNumber(data.unadoptedProtectionNumber) &&
    Array.isArray(data.pendingChangeIds) &&
    data.pendingChangeIds.every(isUuid)
  );
}

function isOneOf(value: unknown, names: readonly string[]): boolean {
  return typeof value === 'string' && names.includes(value);
}

function isWithin(value: unknown, [smallest, largest]: readonly [number, number]): boolean {
  return Number.isInteger(value) && Number(value) >= smallest && Number(value) <= largest;
}

function isOptionalProtectionNumber(value: unknown): boolean {
  return value === null || isWithin(value, PROTECTION_NUMBER_RANGE);
}

function isUuid(value: unknown): boolean {
  return typeof value === 'string' && UUID.test(value);
}
