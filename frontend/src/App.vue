<template>
  <router-view />
</template>

<script setup>
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

:root {
  --pc-ink: #111827;
  --pc-muted: #6b7280;
  --pc-line: rgba(17, 24, 39, 0.1);
  --pc-blue: #18a0fb;
  --pc-purple: #a259ff;
  --pc-green: #1bc47d;
  --pc-orange: #ffb020;
  --pc-red: #f24e1e;
  --pc-paper: #ffffff;
  --pc-canvas: #f7f8fb;
  --pc-shadow: 0 18px 40px rgba(17, 24, 39, 0.08);
  --pc-sketch-shadow: 5px 6px 0 rgba(17, 24, 39, 0.06);
}

body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  color: var(--pc-ink);
  background: var(--pc-canvas);
}

#app {
  width: 100%;
  min-height: 100vh;
}

.el-card {
  border-color: var(--pc-line) !important;
  border-radius: 14px !important;
  box-shadow: var(--pc-sketch-shadow) !important;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.el-card:hover {
  transform: translateY(-2px);
  box-shadow: 8px 10px 0 rgba(17, 24, 39, 0.06) !important;
}

.el-button {
  border-radius: 999px !important;
  font-weight: 700 !important;
}

.el-button--primary {
  background: var(--pc-blue) !important;
  border-color: var(--pc-blue) !important;
  color: #fff !important;
}

.el-button--primary:hover,
.el-button--primary:focus,
.el-button--primary:active {
  background: #0b8fe8 !important;
  border-color: #0b8fe8 !important;
  color: #fff !important;
}

.el-button--primary.is-disabled,
.el-button--primary.is-disabled:hover,
.el-button--primary.is-disabled:focus {
  background: rgba(24, 160, 251, 0.5) !important;
  border-color: rgba(24, 160, 251, 0.1) !important;
  color: #fff !important;
}

.el-button.is-link.el-button--primary,
.el-button.is-text.el-button--primary {
  background: transparent !important;
  border-color: transparent !important;
  color: var(--pc-blue) !important;
}

.el-button.is-link.el-button--primary:hover,
.el-button.is-text.el-button--primary:hover {
  color: #0b8fe8 !important;
}

.el-button--success {
  background: var(--pc-green) !important;
  border-color: var(--pc-green) !important;
  color: #fff !important;
}

.el-button--warning {
  background: var(--pc-orange) !important;
  border-color: var(--pc-orange) !important;
  color: #111827 !important;
}

.el-button--danger {
  background: var(--pc-red) !important;
  border-color: var(--pc-red) !important;
  color: #fff !important;
}

.el-table {
  border-radius: 12px;
  overflow: hidden;
}

.el-dialog {
  border-radius: 18px !important;
}

.el-tag {
  border-radius: 999px !important;
  font-weight: 700;
}
</style>
