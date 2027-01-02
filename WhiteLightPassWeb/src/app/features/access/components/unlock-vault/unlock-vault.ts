import { Component, afterRenderEffect, computed, inject, signal, viewChild } from '@angular/core';

import { afterPaint } from '../../../../shared/after-paint';
import { PassphraseField } from '../../../../shared/passphrase-field/passphrase-field';
import { ErrorCode } from '../../../../shared/result/error-code';
import { ERROR_MESSAGES } from '../../../../shared/result/error-messages';
import { ContractError } from '../../../../shared/result/result';
import { WarningDialog } from '../../../../shared/warning-dialog/warning-dialog';
import { Access } from '../../shared/service/access';

@Component({
  selector: 'app-unlock-vault',
  imports: [PassphraseField, WarningDialog],
  templateUrl: './unlock-vault.html',
})
export class UnlockVault {
  private readonly access = inject(Access);

  protected readonly passphrase = signal('');
  protected readonly passphraseError = signal('');
  private readonly failure = signal('');
  /** The warnings to accept before opening. They are shown while there are any. */
  protected readonly warnings = signal<readonly string[]>([]);
  protected readonly isWorking = signal(false);
  /** The copy cannot be opened with any passphrase, so none is asked. US-014 replaces this. */
  protected readonly isCopyTampered = computed(() => this.access.state() === 'TAMPERED_COPY');
  protected readonly errorMessage = computed(() =>
    this.isCopyTampered() ? ERROR_MESSAGES[ErrorCode.TamperedCopy] : this.failure(),
  );

  private readonly field = viewChild(PassphraseField);

  constructor() {
    // Ready to write at the beginning and after each attempt, which takes the focus away.
    // After rendering, because until then the field is still disabled.
    afterRenderEffect(() => {
      if (!this.isWorking() && this.warnings().length === 0) this.field()?.focus();
    });
  }

  protected changePassphrase(passphrase: string): void {
    this.passphrase.set(passphrase);
    this.passphraseError.set('');
  }

  protected async unlock(isWarningAccepted = false): Promise<void> {
    if (this.isWorking() || this.isCopyTampered()) return;
    this.warnings.set([]);
    this.passphraseError.set('');
    this.failure.set('');

    // Asking for the warning is immediate: only the real work is announced.
    this.isWorking.set(isWarningAccepted);
    if (isWarningAccepted) await afterPaint();
    const result = await this.access.unlock(this.passphrase(), isWarningAccepted);
    this.isWorking.set(false);
    // If it opened, the state of the access changed, and with it the screen.
    if (result.isSuccess) this.passphrase.set('');
    else this.show(result.error);
  }

  private show(error: ContractError): void {
    if (error.code === ErrorCode.InvalidData) {
      this.passphraseError.set(error.details.join(' '));
      return;
    }
    if (error.code === ErrorCode.MissingConfirmation) {
      this.warnings.set(error.details);
      return;
    }
    const isUseless =
      error.code === ErrorCode.IncorrectUnlock || error.code === ErrorCode.TamperedCopy;
    if (isUseless) this.passphrase.set('');
    this.failure.set(error.fullMessage);
  }
}
