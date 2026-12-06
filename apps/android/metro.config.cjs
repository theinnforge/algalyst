const { getDefaultConfig } = require('expo/metro-config');

// Expo discovers the npm workspace root and linked shared source automatically.
module.exports = getDefaultConfig(__dirname);
