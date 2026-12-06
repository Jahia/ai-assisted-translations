import {defineConfig} from 'vite';
import jahiaFederationPlugin from '@jahia/vite-federation-plugin';

export default defineConfig(({mode}) => ({
    build: {
        outDir: 'src/main/resources/javascript/apps',
        emptyOutDir: true,
        minify: mode !== 'development',
        sourcemap: mode === 'development'
    },
    plugins: [
        jahiaFederationPlugin({
            exposes: {
                './init': './src/javascript/init.ts'
            }
        })
    ]
}));
