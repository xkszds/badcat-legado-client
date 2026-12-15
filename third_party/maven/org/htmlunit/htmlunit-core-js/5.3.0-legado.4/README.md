# Required binary dependency

This Maven coordinate is the custom Legado fork, not the stock Maven Central artifact:

`org.htmlunit:htmlunit-core-js:5.3.0-legado.4`

Pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`

Upstream artifact path:
`third_party/maven/org/htmlunit/htmlunit-core-js/5.3.0-legado.4/htmlunit-core-js-5.3.0-legado.4.jar`

The exact upstream JAR is stored in this directory. Verified Git blob SHA-1:
`d240cdd66f5269ed33da53cde7e4e690cee6e162`

Verified upstream SHA-256:
`d720f34285515025e4ccc80a5b92aed42cb26c03a7715ca53583d2c74ae51df7`

Do not substitute stock Maven Central `5.3.0`: Legado's Rhino source relies on fork-specific behavior. Licensing and source provenance are documented in the pinned upstream `app/src/main/assets/licenses/htmlunit-core-js/5.3.0-legado.4/` records and the corresponding third-party source revisions.
