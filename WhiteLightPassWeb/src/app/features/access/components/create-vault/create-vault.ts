import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { afterPaint } from '../../../../shared/after-paint';
import { PassphraseField } from '../../../../shared/passphrase-field/passphrase-field';
import { ErrorCode } from '../../../../shared/result/error-code';
import { ContractError } from '../../../../shared/result/result';
import { WarningDialog } from '../../../../shared/warning-dialog/warning-dialog';
import { Access } from '../../shared/service/access';

@Component({
  selector: 'app-create-vault',
  imports: [PassphraseField, RouterLink, WarningDialog],
  templateUrl: './create-vault.html',
})
export class CreateVault {
  private readonly access = inject(Access);

  protected readonly passphrase = signal('');
  protected readonly repetition = signal('');
  protected readonly passphraseError = signal('');
  protected readonly isRepetitionDifferent = signal(false);
  protected readonly errorMessage = signal('');
  /** The warnings to accept before creating. They are shown while there are any. */
  protected readonly warnings = signal<readonly string[]>([]);
  protected readonly isWorking = signal(false);

  protected changePassphrase(passphrase: string): void {
    this.passphrase.set(passphrase);
    this.passphraseError.set('');
  }

  protected changeRepetition(repetition: string): void {
    this.repetition.set(repetition);
    this.isRepetitionDifferent.set(false);
  }

  protected async create(areWarningsAccepted = false): Promise<void> {
    if (this.isWorking()) return;
    const passphrase = this.passphrase();
    this.warnings.set([]);
    this.passphraseError.set('');
    this.errorMessage.set('');
    this.isRepetitionDifferent.set(passphrase !== '' && passphrase !== this.repetition());
    if (this.isRepetitionDifferent()) return;

    // Asking for the warnings is immediate: only the real work is announced.
    this.isWorking.set(areWarningsAccepted);
    if (areWarningsAccepted) await afterPaint();
    const result = await this.access.create(passphrase, {
      acceptsNoRecovery: areWarningsAccepted,
      acceptsBrowserRisk: areWarningsAccepted,
    });
    this.isWorking.set(false);
    if (result.isSuccess) this.forget();
    else this.show(result.error);
  }

  // The state of the access changed, and with it the screen.
  private forget(): void {
    this.passphrase.set('');
    this.repetition.set('');
  }

  private show(error: ContractError): void {
    if (error.code === ErrorCode.InvalidData) this.passphraseError.set(error.details.join(' '));
    else if (error.code === ErrorCode.MissingConfirmation) this.warnings.set(error.details);
    else this.errorMessage.set(error.fullMessage);
  }
}
