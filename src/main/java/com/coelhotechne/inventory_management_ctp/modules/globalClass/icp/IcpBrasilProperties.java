package com.coelhotechne.inventory_management_ctp.modules.globalClass.icp;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.core.io.Resource;
import org.springframework.util.unit.DataSize;

import java.time.Duration;

//Raizes da ICP-Brasil (confianca) e ACs intermediarias (so ajudam a montar a cadeia), em PEM.
//Atualize quando o ITI credenciar ACs novas (README, secao da importacao de NF-e)
@ConfigurationProperties("app.icp-brasil")
public record IcpBrasilProperties(
        @DefaultValue("classpath:icp-brasil/roots.pem")
        Resource trustRoots,
        @DefaultValue("classpath:icp-brasil/intermediates.pem")
        Resource intermediates,
        @DefaultValue Crl crl
) {
    //Consulta de revogacao pelas LCRs publicadas pelas ACs (endereco no proprio certificado)
    public record Crl(
            @DefaultValue("true")
            boolean enabled,
            //true: sem conseguir baixar a LCR, aceita o certificado (registra aviso). false: recusa com 503
            @DefaultValue("false")
            boolean failOpen,
            @DefaultValue("5s")
            Duration connectTimeout,
            @DefaultValue("30s")
            Duration readTimeout,
            @DefaultValue("50MB")
            DataSize maxSize,
            //LCR vencida (proxima atualizacao ja passou) ainda usada por este tempo se a AC estiver fora do ar
            @DefaultValue("12h")
            Duration staleGrace,
            //Depois de uma falha de download, espera este tempo antes de tentar a mesma LCR de novo
            @DefaultValue("1m")
            Duration retryAfterFailure
    ) {
    }
}
