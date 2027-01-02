import { DeviceData, INITIAL_DEVICE_DATA } from '../model/device-data';
import { readDeviceDataFormat, writeDeviceDataFormat } from './device-data-format';

const INITIAL_JSON =
  '{"accessState":"LOCKED","connectionState":"DISCONNECTED","lockMinutes":5,"clearSeconds":20,"hasClipboardToClear":false,"confirmedProtectionId":null,"confirmedProtectionNumber":null,"unadoptedProtectionNumber":null,"pendingChangeIds":[]}';

describe('device data format', () => {
  // EST-42
  it('given the data of a new vault, when writing them, then they have the agreed names', () => {
    // Given, When, Then
    expect(writeDeviceDataFormat({ ...INITIAL_DEVICE_DATA, accessState: 'LOCKED' })).toBe(
      INITIAL_JSON,
    );
  });

  it('given every value, when writing and reading them, then they are the same', () => {
    // Given
    const data: DeviceData = {
      accessState: 'TAMPERED_COPY',
      connectionState: 'AWAITING_PROTECTION',
      lockMinutes: 30,
      clearSeconds: 10,
      hasClipboardToClear: true,
      confirmedProtectionId: '3f0c2a51-7c1e-4d6b-9a37-5b1d2e8f4c60',
      confirmedProtectionNumber: 4_294_967_295,
      unadoptedProtectionNumber: 2,
      pendingChangeIds: ['a1b2c3d4-e5f6-4789-8abc-def012345678'],
    };

    // When
    const read = readDeviceDataFormat(writeDeviceDataFormat(data));

    // Then
    expect(read).toEqual(data);
  });

  it('given an open vault, when writing the data, then they say that it is locked', () => {
    // Given, When
    const read = readDeviceDataFormat(
      writeDeviceDataFormat({ ...INITIAL_DEVICE_DATA, accessState: 'OPEN' }),
    );

    // Then
    expect(read?.accessState).toBe('LOCKED');
  });

  it.each([
    ['"LOCKED"', '"Locked"'],
    ['"DISCONNECTED"', 'null'],
    ['"lockMinutes":5', '"lockMinutes":0'],
    ['"lockMinutes":5', '"lockMinutes":"5"'],
    ['"clearSeconds":20', '"clearSeconds":61'],
    ['false', '"false"'],
    ['"confirmedProtectionId":null', '"confirmedProtectionId":"x"'],
    ['"unadoptedProtectionNumber":null', '"unadoptedProtectionNumber":-1'],
    ['[]', '[1]'],
    [',"pendingChangeIds":[]', ''],
    ['}', ''],
  ])('given %s as %s, when reading the data, then they are not understood', (valid, broken) => {
    // Given
    const changed = INITIAL_JSON.replace(valid, broken);

    // When, Then
    expect(changed).not.toBe(INITIAL_JSON);
    expect(readDeviceDataFormat(changed)).toBeNull();
  });

  it.each([undefined, null, 5, '[]', 'null'])(
    'given %s in place of the data, when reading them, then they are not understood',
    (saved) => {
      // Given, When, Then
      expect(readDeviceDataFormat(saved)).toBeNull();
    },
  );
});
