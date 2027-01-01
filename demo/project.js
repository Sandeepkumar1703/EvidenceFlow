const el = id => document.getElementById(id)

const value = id => el(id).value.trim()

const form = el('review')
const history = []

let download
let lookup
let pendingReview

const lookupHint =
    'Optional public lookup. Skip this for private repositories.'

const identityPattern =
    /^[A-Za-z_$][A-Za-z0-9_$]*(?:\.[A-Za-z_$][A-Za-z0-9_$]*)*#[A-Za-z_$][A-Za-z0-9_$]*(?:\((?:String|int)\)(?:\[(?:[1-9][0-9]{0,3}|10000)\])?)?$/

function requiredIdentities() {
    return value('required')
        .split(/\r?\n/)
        .map(x => x.trim())
        .filter(Boolean)
}

function updateRequiredCount() {
    const count = requiredIdentities().length

    el('required-count').textContent =
        `${count} required test ${count === 1
            ? 'identity'
            : 'identities'}`
}

function element(tag, text, className) {
    const node = document.createElement(tag)

    if (text !== undefined) {
        node.textContent = text
    }

    if (className) {
        node.className = className
    }

    return node
}

function resetReport() {
    if (download) {
        URL.revokeObjectURL(download)
        download = undefined
    }

    el('save').hidden = true
    el('save').removeAttribute('href')

    el('result').textContent =
        'No report selected.'
}

function validSummary(summary, requiredCount) {
    if (!summary ||
        summary.required !== requiredCount ||
        !Number.isInteger(summary.required) ||
        summary.required < 1 ||
        summary.required > 100) {

        return false
    }

    const fields = [
        'observed',
        'executed',
        'passed',
        'failed',
        'errors',
        'skipped',
        'missing',
        'undeclared',
        'requiredExecuted',
        'requiredSkipped',
        'coverageBasisPoints'
    ]

    if (fields.every(key => summary[key] === null)) {
        return true
    }

    if (!fields.every(key =>
        Number.isInteger(summary[key]) &&
        summary[key] >= 0)) {

        return false
    }

    if (fields.some(key =>
        key !== 'coverageBasisPoints' &&
        summary[key] > 100)) {

        return false
    }

    return (
        summary.coverageBasisPoints <= 10000 &&

        summary.executed ===
            summary.passed +
            summary.failed +
            summary.errors &&

        summary.observed ===
            summary.executed +
            summary.skipped &&

        summary.required ===
            summary.requiredExecuted +
            summary.requiredSkipped +
            summary.missing &&

        summary.observed ===
            summary.requiredExecuted +
            summary.requiredSkipped +
            summary.undeclared &&

        summary.requiredExecuted <= summary.executed &&

        summary.requiredSkipped <= summary.skipped &&

        summary.coverageBasisPoints === Math.round(
            summary.requiredExecuted *
            10000 /
            summary.required
        )
    )
}

function renderSummary(summary) {
    const section = element(
        'section',
        undefined,
        'summary-section'
    )

    section.append(
        element('h3', 'Test outcome summary')
    )

    const grid = element(
        'dl',
        undefined,
        'metric-grid'
    )

    const metrics = [
        ['Required', 'required'],
        ['Observed', 'observed'],
        ['Executed', 'executed'],
        ['Passed', 'passed'],
        ['Failed', 'failed'],
        ['Errors', 'errors'],
        ['Skipped', 'skipped'],
        ['Missing', 'missing'],
        ['Undeclared', 'undeclared']
    ]

    for (const [label, key] of metrics) {
        const metric = element(
            'div',
            undefined,
            'metric'
        )

        const number = summary[key]

        metric.append(
            element('dt', label)
        )

        const count = element(
            'dd',
            number === null
                ? 'Unavailable'
                : String(number),
            'metric-value'
        )

        if (number !== null && number > 0) {
            if (key === 'passed') {
                count.classList.add('positive')
            }

            if (key === 'failed' || key === 'errors') {
                count.classList.add('negative')
            }

            if (key === 'skipped' ||
                key === 'missing' ||
                key === 'undeclared') {

                count.classList.add('caution')
            }
        }

        if (number === null) {
            count.classList.add('unavailable')
        }

        metric.append(count)
        grid.append(metric)
    }

    section.append(grid)

    const coverage = element(
        'div',
        undefined,
        'coverage'
    )

    const points = summary.coverageBasisPoints

    const coverageLabel = element(
        'p',
        points === null
            ? 'Required execution coverage: Unavailable'
            : `Required execution coverage: ${(points / 100).toFixed(2)}%`
    )

    coverage.append(coverageLabel)

    if (points !== null) {
        const progress = document.createElement('progress')

        progress.max = 10000
        progress.value = points

        progress.setAttribute(
            'aria-label',
            'Required execution coverage'
        )

        coverage.append(progress)
    }

    coverage.append(
        element(
            'p',
            'Execution coverage is not the test pass rate.',
            'hint'
        )
    )

    section.append(coverage)

    if (summary.observed === null) {
        section.append(
            element(
                'p',
                'Observed counts are unavailable because the evidence could not be accepted for outcome analysis.',
                'hint'
            )
        )
    }

    section.append(
        element(
            'p',
            'Counts represent reported test identities. A skipped parameterized aggregate does not establish the number of individual invocations.',
            'hint'
        )
    )

    return section
}

function display(report) {
    resetReport()

    const result = el('result')

    const verdict = element(
        'div',
        undefined,
        'verdict-row'
    )

    const title = element(
        'strong',
        report.verdict,
        'verdict'
    )

    if (report.verdict === 'CONSISTENT') {
        title.classList.add('positive')
    } else if (report.verdict === 'FAILED') {
        title.classList.add('negative')
    } else {
        title.classList.add('caution')
    }

    verdict.append(
        title,
        element('span', report.gate, 'gate')
    )

    result.replaceChildren(verdict)

    result.append(
        element(
            'p',
            report.project + ' · ' + report.branch
        ),

        element('p', report.repository),

        element(
            'p',
            'Target revision: ' + report.target,
            'revision'
        ),

        element(
            'p',
            'Claimed revision: ' + report.tested,
            'revision'
        ),

        element(
            'p',
            'Unauthenticated upload · ' +
            report.reviewedAt,
            'hint'
        )
    )

    result.append(
        renderSummary(report.summary)
    )

    for (const [label, ids] of [
        ['Required test identities', report.required],
        ['Observed test identities', report.observed]
    ]) {
        const details = element('details', undefined, 'finding-group')
        details.append(element('summary', label + (ids ? ' (' + ids.length + ')' : ' · unavailable')))
        if (ids?.length) {
            const list = element('ul')
            for (const id of ids) list.append(element('li', id))
            details.append(list)
        } else {
            details.append(element('p', ids ? 'No tests observed.' : 'Reports could not be evaluated.'))
        }
        result.append(details)
    }

    const findings = element(
        'section',
        undefined,
        'findings'
    )

    findings.append(
        element('h3', 'Verification findings')
    )

    const groups = Object.entries(report.findings)

    if (!groups.length) {
        findings.append(
            element(
                'p',
                'No consistency findings. Independent execution proof is still required.'
            )
        )
    }

    for (const [category, reasons] of groups) {
        const group = element(
            'details',
            undefined,
            'finding-group'
        )

        group.open = true

        group.append(
            element(
                'summary',
                `${category} (${reasons.length})`
            )
        )

        const list = document.createElement('ul')

        for (const reason of reasons) {
            list.append(
                element('li', reason)
            )
        }

        group.append(list)
        findings.append(group)
    }

    result.append(findings)

    const action = element(
        'section',
        undefined,
        'next-action'
    )

    action.append(
        element('h3', 'Recommended next action'),
        element('p', report.action)
    )

    result.append(action)

    download = URL.createObjectURL(
        new Blob(
            [JSON.stringify(report, null, 2)],
            {type: 'application/json'}
        )
    )

    el('save').href = download
    el('save').hidden = false

    el('heading').focus()
}

function list() {
    el('names').textContent =
        [...new Set(
            history.map(
                x => x.project + ' · ' + x.repository
            )
        )].join(' / ') ||
        'No projects reviewed in this tab.'

    el('reviews').replaceChildren(
        ...history.map(report => {
            const button = element(
                'button',
                report.project +
                ' · ' +
                report.target.slice(0, 8) +
                ' · ' +
                report.verdict +
                ' · ' +
                report.reviewedAt
            )

            button.type = 'button'

            button.onclick = () => display(report)

            return button
        })
    )
}

function revision() {
    const repository = value('repo')
    const branch = value('branch')
    const target = value('target')

    if (
        !/^https:\/\/github\.com\/[A-Za-z0-9][A-Za-z0-9-]{0,38}\/[A-Za-z0-9_-][A-Za-z0-9._-]{0,99}$/.test(repository) ||
        repository.endsWith('.git')
    ) {
        throw Error(
            'Use https://github.com/owner/repository without .git or a trailing slash.'
        )
    }

    if (
        !/^[A-Za-z0-9_][A-Za-z0-9._/-]{0,127}$/.test(branch) ||
        branch.includes('..') ||
        branch.split('/').some(
            s => !s ||
                s.startsWith('.') ||
                s.endsWith('.') ||
                s.endsWith('.lock')
        )
    ) {
        throw Error(
            'Enter a branch name such as main or feature/cart.'
        )
    }

    if (!/^[a-f0-9]{40}$/.test(target)) {
        throw Error(
            'Enter a full lowercase commit SHA.'
        )
    }

    return {repository, branch, target}
}

el('lookup').onclick = async () => {
    lookup?.abort()

    const current = lookup = new AbortController()

    const status = el('github')

    try {
        const {
            repository,
            branch,
            target
        } = revision()

        status.textContent =
            'Checking public branch…'

        const path = new URL(repository).pathname

        const response = await fetch(
            'https://api.github.com/repos' +
            path +
            '/branches/' +
            encodeURIComponent(branch),
            {
                credentials: 'omit',
                redirect: 'error',
                cache: 'no-store',
                signal: AbortSignal.any([
                    current.signal,
                    AbortSignal.timeout(9000)
                ])
            }
        )

        if (response.status === 404) {
            throw Error(
                'Public branch not found. If this is a private repository, skip this optional lookup.'
            )
        }

        if (!response.ok) {
            throw Error(
                'GitHub lookup unavailable. HTTP ' +
                response.status
            )
        }

        const data = await response.json()

        if (
            data.name !== branch ||
            !/^[a-f0-9]{40}$/.test(data.commit?.sha)
        ) {
            throw Error('Unexpected GitHub response.')
        }

        if (!current.signal.aborted) {
            status.textContent =
                (data.commit.sha === target
                    ? 'Matches'
                    : 'Differs from') +
                ' current branch tip ' +
                data.commit.sha +
                '. This does not prove test execution.'
        }

    } catch (error) {
        if (!current.signal.aborted) {
            status.textContent = error.message
        }
    }
}

async function base64(file) {
    const bytes = new Uint8Array(
        await file.arrayBuffer()
    )

    let text = ''

    for (let i = 0; i < bytes.length; i += 8192) {
        text += String.fromCharCode(
            ...bytes.subarray(i, i + 8192)
        )
    }

    return btoa(text)
}

form.oninput = () => {
    lookup?.abort()

    el('github').textContent = lookupHint
    el('notice').textContent = ''

    updateRequiredCount()
    resetReport()
}

form.onsubmit = async event => {
    event.preventDefault()

    if (pendingReview) return

    const current = new AbortController()

    pendingReview = current

    lookup?.abort()

    const notice = el('notice')

    resetReport()

    notice.textContent = 'Checking evidence…'

    const controls = [
        ...form.elements,
        el('clear')
    ]

    controls.forEach(c => c.disabled = true)

    try {
        const fields = revision()
        const project = value('project')

        if (
            !/^[A-Za-z0-9][A-Za-z0-9 ._-]{0,79}$/.test(project)
        ) {
            throw Error(
                'Use letters, digits, spaces, dots, hyphens or underscores for the project name.'
            )
        }

        const required = requiredIdentities()

        if (
            !required.length ||
            required.length > 100 ||
            new Set(required).size !== required.length
        ) {
            throw Error(
                'List 1–100 distinct required test identities.'
            )
        }

        const kinds = new Map()

        for (const id of required) {
            if (
                id.length > 256 ||
                !identityPattern.test(id)
            ) {
                throw Error(
                    'Unsupported test identity: ' + id
                )
            }

            const base = id.split('(')[0]

            const kind = !id.includes('(')
                ? 'plain'
                : id.slice(
                    id.indexOf('('),
                    id.indexOf(')') + 1
                ) + (
                    id.includes('[')
                        ? ':indexed'
                        : ':aggregate'
                )

            if (
                kinds.has(base) &&
                kinds.get(base) !== kind
            ) {
                throw Error(
                    'Mixed identity forms are not supported: ' +
                    base
                )
            }

            kinds.set(base, kind)
        }

        const manifest = el('manifest').files[0]

        const reports = [...el('xml').files]

        if (
            !manifest?.size ||
            manifest.size > 16384
        ) {
            throw Error(
                'Select a nonempty manifest up to 16 KiB.'
            )
        }

        if (
            !reports.length ||
            reports.length > 16 ||
            reports.some(f =>
                !f.size ||
                f.size > 262144 ||
                !/^TEST-[A-Za-z0-9_$.-]+\.xml$/.test(f.name)
            ) ||
            reports.reduce(
                (sum, f) => sum + f.size,
                0
            ) > 524288
        ) {
            throw Error(
                'Select 1–16 TEST-*.xml reports within the size limits.'
            )
        }

        const files = await Promise.all(
            reports.map(async f => ({
                name: f.name,
                base64: await base64(f)
            }))
        )

        const response = await fetch(
            '/api/review',
            {
                method: 'POST',
                credentials: 'omit',
                redirect: 'error',

                headers: {
                    'Content-Type': 'application/json',
                    'X-VeriGate': 'verify'
                },

                signal: AbortSignal.any([
                    current.signal,
                    AbortSignal.timeout(72000)
                ]),

                body: JSON.stringify({
                    ...fields,
                    project,
                    required,
                    manifest: await base64(manifest),
                    files
                })
            }
        )

        const report = await response.json()

        if (!response.ok) {
            throw Error(
                report.error || 'Request rejected.'
            )
        }

        if (
            report.gate !== 'BLOCK' ||
            report.target !== fields.target ||
            report.repository !== fields.repository ||
            report.branch !== fields.branch ||
            report.project !== project ||
            report.provenance !== 'UNAUTHENTICATED_UPLOAD' ||
            !Array.isArray(report.required) ||
            report.required.length !== required.length ||
            new Set(report.required).size !== required.length ||
            !required.every(id => report.required.includes(id)) ||
            !validSummary(report.summary, required.length) ||
            (report.summary.observed === null
                ? report.observed !== null
                : !Array.isArray(report.observed) ||
                  report.observed.length !== report.summary.observed ||
                  new Set(report.observed).size !== report.observed.length ||
                  !report.observed.every(id => typeof id === 'string' && identityPattern.test(id))) ||
            !report.findings ||
            typeof report.findings !== 'object' ||
            Array.isArray(report.findings) ||
            !Object.values(report.findings).every(
                reasons => Array.isArray(reasons) &&
                    reasons.every(
                        reason => typeof reason === 'string'
                    )
            )
        ) {
            throw Error(
                'Unexpected or incompatible verification response.'
            )
        }

        if (current.signal.aborted) return

        display(report)

        history.unshift(report)
        history.splice(10)

        list()

        notice.textContent =
            'Review complete. ' +
            report.verdict +
            '. Gate blocked.'

    } catch (error) {
        if (!current.signal.aborted) {
            notice.textContent =
                'No decision. ' + error.message
        }

    } finally {
        if (pendingReview === current) {
            pendingReview = undefined

            controls.forEach(
                c => c.disabled = false
            )
        }
    }
}

function clearSession() {
    pendingReview?.abort()
    lookup?.abort()

    form.reset()
    form.oninput()

    history.length = 0

    list()
}

el('clear').onclick = clearSession

window.addEventListener(
    'pagehide',
    clearSession
)

updateRequiredCount()
