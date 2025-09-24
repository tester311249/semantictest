import groovy.json.JsonOutput

/**
 * Validates the deployment by checking the image tags and pod status.
 *
 * @param releaseName The name of the release to validate.
 * @param flags Additional flags for kubectl commands (optional).
 */
class ValidationHelm implements Serializable {
    public void prepare(){
        this.bootstrapKeyRing = getBootstrapKeyRing()
        addCABundle()
        assTlsKey()
        addTlsCrt()
        addAnnotations()
        addExcludedContainers()
        addPubKey()
    }

    private void addCABundle()
    {
        this.CredentialsList.add(script.string(this.bootstrapKeyRing.caBundle, variable: 'CA_BUNDLE_VARIABLE_NAME'))
        this.helmArgs.append("--set caBundle=\${CA_BUNDLE_VARIABLE_NAME}")
    }
    private void addTlsKey()
    {
        this.CredentialsList.add(script.string(this.bootstrapKeyRing.tlsKey, variable: 'TLS_KEY_VARIABLE_NAME'))
        this.helmArgs.append("--set-file caBundle=\${TLS_KEY_VARIABLE_NAME}")
    }

    private String createAnnotationJSON() {
        String envsToProcess = PipelineUtils.getFromEnvVarsParamsOrDefault(
                this.script, 'VALID_ENV_LIST', this.script.env.ENV_TYPE)
        Map annotationMap = [:]
        envsToProcess.split(',').each { envName ->
            Map<String, String> envKeyRing = new PromotionUtils(script).getSignKeyIds(
                    Environments.valueOf(envName.toUpperCase())
            )
            envKeyRing.annotation.split(';').each { keyAnnotation ->
                script.withCredentials([
                        script.usernamePassword(
                                credentialsId: keyAnnotation,
                                usernameVariable: 'KEY_ID',
                                passwordVariable: 'KEY_VALUE'
                        )
                ]) {
                    Map<String, String> annotationKeyValue = [(script.env.KEY_ID): script.env.KEY_VALUE]
                    annotationMap.put(keyAnnotation.replaceAll("-annotation\$", "-pub"), annotationKeyValue)
                }

            }

String content = JsonOutput.toJson(annotationMap)
            script.writeFile(
                file: 'annotations.json',
                text: content
            )
        }
    }


private void addPubKey() {
String envsToProcess = PipelineUtils.getFromEnvVarsParamsOrDefault(this.script, 'VALID_ENV_LIST', this.script.env.ENV_TYPE)
    Map pubKeyMap = [:]
    envsToProcess.split(',').each { envName ->
        Map<String, String> envKeyRing = new PromotionUtils(script).getSignKeyIds(
                Environments.valueOf(envName.toUpperCase())
        )
        envKeyRing.pubKeys.split(';').each { keyPub ->
            this.credentialsList.add(script.file(credentialsId: keyPub, variable: keyPub.replaceAll('-', '_').toUpperCase()))
            this.helmArgs.append("--set-file ab-digital-signature.jenkins.cm.${keyPub}=\${${keyPub.replaceAll('-', '_').toUpperCase()}}")

        }
    }

}