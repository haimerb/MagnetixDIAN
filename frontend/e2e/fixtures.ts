import { test as base } from '@playwright/test'

export { expect } from '@playwright/test'

export const test = base

test.setTimeout(30000)