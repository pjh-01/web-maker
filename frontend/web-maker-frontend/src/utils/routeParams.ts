/**
 * 路由动态段 id（如 Snowflake）：必须保持为字符串，禁止使用 Number()，避免精度丢失。
 * 调用后端接口时，凡 appId、userId、主键 id 等 Long 类型参数也应传字符串（见 `api/typings.d.ts` 中请求类型）。
 */
export function routeParamAsString(
  param: string | string[] | undefined | null
): string {
  if (param == null) return ''
  return Array.isArray(param) ? String(param[0] ?? '') : String(param)
}
