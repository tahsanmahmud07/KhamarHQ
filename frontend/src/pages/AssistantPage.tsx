import { FormEvent, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { ApiClientError } from '../api/client';
import { api } from '../api/endpoints';
import { useAuth } from '../context/AuthContext';
import { useFarm } from '../context/FarmContext';
import { ErrorNotice } from '../components/ErrorNotice';
import { assistantSchema } from '../validation/schemas';
import ui from '../styles/ui.module.css';

interface ChatMessage {
  id: string;
  role: 'user' | 'assistant';
  text: string;
  unavailableNote?: boolean;
}

export function AssistantPage() {
  const { t } = useTranslation();
  const { language } = useAuth();
  const { activeFarmId } = useFarm();

  const [question, setQuestion] = useState('');
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [fieldError, setFieldError] = useState('');
  const [apiError, setApiError] = useState<unknown>(null);
  const [sending, setSending] = useState(false);

  if (!activeFarmId) {
    return <p>{t('onboarding.subtitle')}</p>;
  }

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setFieldError('');
    setApiError(null);
    const parsed = assistantSchema.safeParse({ question });
    if (!parsed.success) {
      setFieldError(parsed.error.issues[0]?.message ?? 'validation.required');
      return;
    }

    const userText = parsed.data.question;
    setMessages((prev) => [...prev, { id: `u-${Date.now()}`, role: 'user', text: userText }]);
    setQuestion('');
    setSending(true);

    try {
      const res = await api.askAssistant(activeFarmId!, { question: userText, language });
      setMessages((prev) => [
        ...prev,
        { id: `a-${Date.now()}`, role: 'assistant', text: res.answer },
      ]);
    } catch (err) {
      if (err instanceof ApiClientError && err.status === 503 && err.fallbackText) {
        setMessages((prev) => [
          ...prev,
          {
            id: `f-${Date.now()}`,
            role: 'assistant',
            text: err.fallbackText!,
            unavailableNote: true,
          },
        ]);
      } else {
        setApiError(err);
      }
    } finally {
      setSending(false);
    }
  }

  return (
    <div className={ui.stack}>
      <div>
        <h1>{t('assistant.title')}</h1>
        <p className={ui.muted}>{t('assistant.subtitle')}</p>
      </div>

      <ErrorNotice error={apiError} />

      <div className={`${ui.card} ${ui.chatList}`} aria-live="polite">
        {messages.length === 0 ? (
          <p className={ui.muted}>{t('assistant.empty')}</p>
        ) : (
          messages.map((m) => (
            <div key={m.id} className={m.role === 'user' ? ui.chatUser : ui.chatAssistant}>
              {m.unavailableNote && (
                <div className={ui.muted} style={{ marginBottom: '0.35rem', fontWeight: 600 }}>
                  {t('assistant.aiUnavailableNote')}
                </div>
              )}
              <div>{m.text}</div>
            </div>
          ))
        )}
      </div>

      <form className={`${ui.card} ${ui.stack}`} onSubmit={handleSubmit} noValidate>
        <div className={ui.field}>
          <label htmlFor="asst-q" className={ui.label}>
            {t('assistant.placeholder')}
          </label>
          <textarea
            id="asst-q"
            className={ui.textarea}
            rows={2}
            value={question}
            onChange={(e) => setQuestion(e.target.value)}
          />
          {fieldError && <span className={ui.fieldError}>{t(fieldError)}</span>}
        </div>
        <div>
          <button type="submit" className={ui.button} disabled={sending}>
            {sending ? t('app.loading') : t('assistant.send')}
          </button>
        </div>
      </form>
    </div>
  );
}
