import { cleanup, configure } from '@testing-library/react';
import { afterEach, beforeEach, vi } from 'vitest';

// Time given to an element to appear, on a busy computer too
configure({ asyncUtilTimeout: 5_000 });

beforeEach(() => {
  // Not provided by jsdom
  window.scrollTo = () => {};
  Element.prototype.scrollIntoView = () => {};
  document.cookie = 'XSRF-TOKEN=token-1; path=/';
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
});
