import { defineConfig } from 'vitest/config';

// The Worker only uses web-standard APIs, which Node also has: tests run in plain Node with a fake EMAIL binding.
export default defineConfig({
  test: {
    include: ['test/**/*.test.ts'],
  },
});
