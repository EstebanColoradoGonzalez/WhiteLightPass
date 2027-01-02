import { Component, ElementRef, input, model, signal, viewChild } from '@angular/core';

/** The texts of a field: its name and what its button says, according to what is in sight. */
export interface PassphraseFieldTexts {
  readonly label: string;
  readonly show: string;
  readonly hide: string;
}

/** Hides what is written, with a button to see it. */
@Component({
  selector: 'app-passphrase-field',
  templateUrl: './passphrase-field.html',
  styleUrl: './passphrase-field.css',
})
export class PassphraseField {
  readonly fieldId = input.required<string>();
  readonly texts = input.required<PassphraseFieldTexts>();
  readonly error = input('');
  readonly isDisabled = input(false);
  readonly value = model('');

  protected readonly isVisible = signal(false);
  private readonly field = viewChild.required<ElementRef<HTMLInputElement>>('field');

  focus(): void {
    this.field().nativeElement.focus();
  }

  protected write(event: Event): void {
    this.value.set((event.target as HTMLInputElement).value);
  }
}
