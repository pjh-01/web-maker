import { DEPLOY_SITE_ORIGIN } from '@/config/runtimeEnv'

/** deployKey 是否存在有效值（非 null/空串） */
export function hasValidDeployKey(key?: string | null): boolean {
  return key != null && String(key).trim() !== ''
}

/** 构建部署访问地址：http://localhost/{deployKey}/ */
export function buildDeployUrl(deployKey: string): string {
  const k = String(deployKey).trim()
  return `${DEPLOY_SITE_ORIGIN}/${k}/`
}

/** 新标签页打开部署站点 */
export function openDeploySite(deployKey: string) {
  window.open(buildDeployUrl(deployKey), '_blank', 'noopener,noreferrer')
}
