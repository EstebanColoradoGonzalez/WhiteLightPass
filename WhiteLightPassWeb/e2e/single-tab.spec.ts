import { expect, test } from '@playwright/test';

import { ALREADY_OPEN, VaultPage } from './vault-page';

// US-001 QA-13
test('US-001 QA-13 given an open tab, when opening another, then it only says so until the first is closed', async ({
  page,
  context,
}) => {
  // Given
  const first = new VaultPage(page);
  await first.open();
  await first.create();

  // When
  const second = new VaultPage(await context.newPage());
  await second.open();

  // Then
  await expect(second.page.getByText(ALREADY_OPEN, { exact: true })).toBeVisible();
  await expect(second.page.locator('body')).toHaveText(ALREADY_OPEN);
  await expect(first.emptyList).toBeVisible();

  // When
  await first.page.close();
  await second.page.reload();

  // Then
  await second.expectLocked();
});
