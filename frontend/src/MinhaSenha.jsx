import { useState } from 'react'
import { api } from './api'

export default function MinhaSenha() {
  const [msg, setMsg] = useState('')
  const [ocupado, setOcupado] = useState(false)

  async function trocar(e) {
    e.preventDefault()
    const form = e.target
    setOcupado(true)
    try {
      await api('/minha-senha', 'PUT', Object.fromEntries(new FormData(form)))
      form.reset()
      setMsg('Senha alterada.')
    } catch (x) { setMsg(x.message) }
    setOcupado(false)
  }

  return (
    <>
      <h1>Minha senha</h1>
      <form onSubmit={trocar}>
        <input name="atual" aria-label="Senha atual" placeholder="Senha atual" type="password" required />
        <input name="nova" aria-label="Nova senha" placeholder="Nova senha (8 ou mais)" type="password"
          autoComplete="new-password" minLength={8} maxLength={72} required />
        <button disabled={ocupado}>Trocar senha</button>
      </form>
      <p role="status">{msg}</p>
    </>
  )
}
