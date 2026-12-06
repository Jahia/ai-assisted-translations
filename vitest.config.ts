import {defineConfig} from 'vitest/config';

// The tests run without the federation plugin of vite.config.ts, which supports the build only.
export default defineConfig({
    test: {
        include: ['src/javascript/**/*.test.{ts,tsx}']
    }
});
