type EnvProfile = 'local' | 'prod'

const DEFAULT_ENV_PROFILE: EnvProfile = 'local'

function normalizeProfile(profile?: string): EnvProfile {
  return profile === 'prod' ? 'prod' : DEFAULT_ENV_PROFILE
}

function trimTrailingSlash(value: string): string {
  return value.replace(/\/+$/, '')
}

function pickByProfile(localValue?: string, prodValue?: string): string {
  const profile = normalizeProfile(import.meta.env.VITE_ENV_PROFILE)
  const local = localValue?.trim()
  const prod = prodValue?.trim()
  if (profile === 'prod') {
    return prod || local || ''
  }
  return local || prod || ''
}

export const ENV_PROFILE = normalizeProfile(import.meta.env.VITE_ENV_PROFILE)

export const API_BASE_URL = trimTrailingSlash(
  pickByProfile(
    import.meta.env.VITE_LOCAL_API_BASE_URL,
    import.meta.env.VITE_PROD_API_BASE_URL,
  ) || '/api',
)

export const DEPLOY_SITE_ORIGIN = trimTrailingSlash(
  pickByProfile(
    import.meta.env.VITE_LOCAL_DEPLOY_SITE_ORIGIN,
    import.meta.env.VITE_PROD_DEPLOY_SITE_ORIGIN,
  ) || (typeof window !== 'undefined' ? window.location.origin : 'http://localhost'),
)

