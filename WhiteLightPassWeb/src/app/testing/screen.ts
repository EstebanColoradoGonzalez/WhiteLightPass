import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Type } from '@angular/core';

import { eventually } from './eventually';

/** Uses a screen as a person does: by what is written in it. */
export class Screen {
  private constructor(private readonly fixture: ComponentFixture<unknown>) {}

  static async show(component: Type<unknown>): Promise<Screen> {
    const fixture = TestBed.createComponent(component);
    await fixture.whenStable();
    return new Screen(fixture);
  }

  get root(): HTMLElement {
    return this.fixture.nativeElement;
  }

  /** Every text in sight, one by one. */
  get texts(): string[] {
    const walker = document.createTreeWalker(this.root, NodeFilter.SHOW_TEXT);
    const texts: string[] = [];
    while (walker.nextNode()) texts.push(walker.currentNode.textContent?.trim() ?? '');
    return texts.filter((text) => text !== '');
  }

  field(label: string): HTMLInputElement {
    const labels = Array.from(this.root.querySelectorAll('label'));
    const found = labels.find(({ textContent }) => textContent === label)?.control;
    if (!found) throw new Error(`There is no field "${label}"`);
    return found as HTMLInputElement;
  }

  /** What is next to a field. */
  reasonOf(label: string): string | null {
    const id = this.field(label).getAttribute('aria-describedby');
    return id && (document.getElementById(id)?.textContent ?? null);
  }

  button(name: string): HTMLButtonElement {
    const found = Array.from(this.root.querySelectorAll('button')).find(
      (button) => (button.ariaLabel ?? button.textContent?.trim()) === name,
    );
    if (!found) throw new Error(`There is no button "${name}"`);
    return found;
  }

  async write(label: string, text: string): Promise<void> {
    const field = this.field(label);
    field.value = text;
    field.dispatchEvent(new Event('input', { bubbles: true }));
    await this.fixture.whenStable();
  }

  async press(name: string): Promise<void> {
    this.button(name).click();
    await this.fixture.whenStable();
  }

  async waitFor(text: string): Promise<void> {
    await eventually(() => this.texts).toContain(text);
  }
}
