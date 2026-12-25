export async function api(caminho, metodo = 'GET', corpo) {
  const token = sessionStorage.getItem('token')
  const r = await fetch('/api' + caminho, {
    method: metodo,
    headers: {
      'Content-Type': 'application/json',
      ...(token && { Authorization: 'Bearer ' + token }),
    },
    body: corpo && JSON.stringify(corpo),
  })
  if (r.status === 401 && token) {
    sessionStorage.clear()
    location.reload()
    return new Promise(() => {}) // aguarda a página recarregar
  }
  if (r.status === 403) throw new Error('Você não tem permissão para isso.')
  const texto = await r.text()
  let dados = null
  try { dados = texto ? JSON.parse(texto) : null } catch { /* resposta sem JSON */ }
  if (!r.ok) throw new Error(dados?.erro || 'Não foi possível concluir. Confira os dados e o backend.')
  return dados
}
