package br.rimonier.ditaaiclaude;

import android.accessibilityservice.AccessibilityButtonController;
import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;

/**
 * Botão flutuante opcional, separado do envio: só existe se o usuário ligar
 * este serviço em Acessibilidade. Não lê a tela de nenhum app.
 */
public class ServicoBotao extends AccessibilityService {

    @Override
    protected void onServiceConnected() {
        getAccessibilityButtonController().registerAccessibilityButtonCallback(
                new AccessibilityButtonController.AccessibilityButtonCallback() {
                    @Override
                    public void onClicked(AccessibilityButtonController c) {
                        ServicoEnvio envio = ServicoEnvio.instancia;
                        if (envio != null) {
                            envio.botaoFlutuante();
                        } else {
                            startActivity(new Intent(ServicoBotao.this, MainActivity.class)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    .putExtra("ditar", true));
                        }
                    }
                });
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) { }

    @Override
    public void onInterrupt() { }
}
