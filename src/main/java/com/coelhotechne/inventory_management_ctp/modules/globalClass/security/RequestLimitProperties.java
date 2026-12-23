package com.coelhotechne.inventory_management_ctp.modules.globalClass.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

@ConfigurationProperties("app.security.limits")
public record RequestLimitProperties(
        @DefaultValue("true")
        boolean rateLimitEnabled,
        //Logins por IP por minuto, certos ou errados. Lojas tem varios funcionarios atras do mesmo IP (NAT) e todos
        //entram na troca de turno: o limite cobre isso. Adivinhar senha fica barrado em outras camadas
        //(3 erros por e-mail + IP bloqueiam por 3 h; 20 erros de varios IPs travam a conta)
        @DefaultValue("30")
        int loginPerMinute,
        //Renovacoes de sessao e saidas por IP por minuto (cada aba renova a cada 15 min)
        @DefaultValue("120")
        int refreshPerMinute,
        //Trocas da propria senha por IP por minuto (exige a senha atual: e tentativa de senha)
        @DefaultValue("10")
        int passwordChangePerMinute,
        //Cadastros de empresa por IP por hora
        @DefaultValue("5")
        int signupPerHour,
        //Notificacoes de adquirentes por IP por minuto
        @DefaultValue("120")
        int webhookPerMinute,
        //Aberturas do link de confirmacao de destinatarios por IP por minuto
        @DefaultValue("30")
        int confirmPerMinute,
        //Tamanho maximo do corpo da requisicao (XML de NF-e e certificado A1 cabem com folga)
        @DefaultValue("2MB")
        DataSize maxRequestSize
) {
}
