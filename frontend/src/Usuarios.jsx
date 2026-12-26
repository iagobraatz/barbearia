import { useCallback, useEffect, useState } from 'react'
import { api } from './api'

const vazio = { login: '', senha: '', perfil: 'ATENDENTE' }

export default function Usuarios() {
  const [itens, setItens] = useState([])
  const [form, setForm] = useState(vazio)
  const [erro, setErro] = useState('')
  const [ocupado, setOcupado] = useState(false)

  const carregar = useCallback(() => api('/usuarios').then(setItens).catch(x => setErro(x.message)), [])
  useEffect(() => { carregar() }, [carregar])

  async function executar(acao) {
    setOcupado(true)
    try { setErro(''); await acao(); await carregar() } catch (x) { setErro(x.message) }
    setOcupado(false)
  }

  const campo = nome => ({
    value: form[nome], onChange: e => setForm({ ...form, [nome]: e.target.value }),
  })

  return (
    <>
      <h1>Usuários</h1>
      <form onSubmit={e => {
        e.preventDefault()
        executar(async () => { await api('/usuarios', 'POST', form); setForm(vazio) })
      }}>
        <input aria-label="Login" placeholder="Login" required maxLength={50} {...campo('login')} />
        <input aria-label="Senha" placeholder="Senha (8 ou mais)" type="password" required
          minLength={8} maxLength={72} autoComplete="new-password" {...campo('senha')} />
        <select aria-label="Perfil" {...campo('perfil')}>
          <option value="ATENDENTE">Atendente</option>
          <option value="ADMIN">Administrador</option>
        </select>
        <button disabled={ocupado}>Adicionar</button>
      </form>
      <p className="erro" role="alert">{erro}</p>
      <ul>
        {itens.map(u => (
          <li key={u.id}>
            <span>{u.login}, {u.perfil === 'ADMIN' ? 'administrador' : 'atendente'}</span>
            <button disabled={ocupado} onClick={() => confirm('Excluir este usuário?') &&
              executar(() => api(`/usuarios/${u.id}`, 'DELETE'))}>Excluir</button>
          </li>
        ))}
      </ul>
    </>
  )
}
