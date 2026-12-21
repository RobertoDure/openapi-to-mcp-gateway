const PREFIX = 'mcpgw.';

export const storage = {
  get(key: string): string {
    try {
      return window.localStorage.getItem(PREFIX + key) ?? '';
    } catch {
      return '';
    }
  },
  set(key: string, value: string): void {
    try {
      window.localStorage.setItem(PREFIX + key, value);
    } catch {
      // Storage can be disabled; the console still works for this session.
    }
  },
  remove(key: string): void {
    try {
      window.localStorage.removeItem(PREFIX + key);
    } catch {
      // Ignore.
    }
  },
};
