import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.smartkrishi.app',
  appName: 'Smart Krishi',
  webDir: 'web',
  server: {
    // Render serves the current web app, so web fixes become available in the
    // installed Android app as soon as Render finishes deploying them.
    url: 'https://namma-raitha-zspv.onrender.com/?client=android',
    cleartext: false
  }
};

export default config;
