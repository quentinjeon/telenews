'use client'

import type { FC } from 'react'
import { Badge } from '@/components/ui/badge'
import type { PromptLayer } from '@/entities/prompt'
import { PROMPT_LAYER_LABEL } from '@/entities/prompt'

interface Props {
  layer: PromptLayer
}

const LAYER_VARIANT: Record<PromptLayer, 'default' | 'secondary' | 'outline'> = {
  LAYER_0: 'outline',
  LAYER_1: 'secondary',
  LAYER_2: 'default',
}

export const PromptLayerBadge: FC<Props> = ({ layer }) => (
  <Badge variant={LAYER_VARIANT[layer]}>{PROMPT_LAYER_LABEL[layer]}</Badge>
)
