import { ref, computed } from 'vue'

const STORAGE_KEY = 'theme-preference'
type Theme = 'dark' | 'light'

const currentTheme = ref<Theme>('dark')
const isDark = computed(() => currentTheme.value === 'dark')

export function useTheme() {
  function applyTheme(theme: Theme) {
    document.documentElement.setAttribute('data-theme', theme === 'light' ? 'light' : '')
    currentTheme.value = theme
    localStorage.setItem(STORAGE_KEY, theme)
  }

  function toggle() {
    applyTheme(isDark.value ? 'light' : 'dark')
  }

  function init() {
    const saved = localStorage.getItem(STORAGE_KEY) as Theme | null
    if (saved) {
      applyTheme(saved)
    }
  }

  init()

  return { currentTheme, isDark, toggle, applyTheme }
}
