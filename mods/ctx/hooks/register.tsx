import type { Register } from 'claude-code'

export const register: Register = on => {
  let percent: number | null = null

  on('session.start', async ($, e, next) => {
    const { context } = await $.session.usage()
    percent = context.percent ?? null
    $.ui.invalidate('ui.render')

    return next(e)
  })

  on('session.measure', async ($, e, next) => {
    percent = e.context.percent ?? null
    $.ui.invalidate('ui.render')

    return next(e)
  })

  on('ui.render', { component: 'AbovePrompt' }, async ($, e, next) => {
    if (e.props.hasSurvey) {
      return next(e)
    }

    // 読み込み直後は measure がまだ届いていないので、直接たずねる
    percent ??= (await $.session.usage()).context.percent ?? null

    // 70%未満は何も出さない（帯ごと消える）
    if (percent === null || percent < 70) {
      return next(e)
    }

    const { Box, Text } = $.ui.resolve(e)

    return (
      <Box width="100%" justifyContent="flex-end">
        <Text dimColor>{percent}%</Text>
      </Box>
    )
  })
}
