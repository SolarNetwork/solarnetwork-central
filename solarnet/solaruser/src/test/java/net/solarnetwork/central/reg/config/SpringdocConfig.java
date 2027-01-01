/* ==================================================================
 * SpringdocConfig.java - 18/12/2026 7:45:00 am
 *
 * Copyright 2026 SolarNetwork.net Dev Team
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License as
 * published by the Free Software Foundation; either version 2 of
 * the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA
 * 02111-1307 USA
 * ==================================================================
 */

package net.solarnetwork.central.reg.config;

import static java.util.Map.entry;
import static java.util.stream.Collectors.toMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.filters.GlobalOpenApiMethodFilter;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import net.solarnetwork.central.c2c.domain.CloudControlConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDataValue;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPollTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryResult;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamRakeTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSettings;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSettingsEntity;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.c2c.domain.UserSettingsEntity;
import net.solarnetwork.central.datum.domain.DatumRecordCounts;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumMetadataFilterMatch;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumAuxiliary;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumComponents;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumMetadataFilterMatch;
import net.solarnetwork.central.datum.domain.StaleAggregateDatum;
import net.solarnetwork.central.datum.export.domain.DestinationConfiguration;
import net.solarnetwork.central.datum.export.domain.OutputConfiguration;
import net.solarnetwork.central.datum.imp.domain.DatumImportReceipt;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumId;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumStreamAliasEntity;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumStreamAliasGrantEntity;
import net.solarnetwork.central.datum.v2.domain.ObjectDatumStreamAliasGrantStream;
import net.solarnetwork.central.din.domain.CredentialConfiguration;
import net.solarnetwork.central.din.domain.EndpointAuthConfiguration;
import net.solarnetwork.central.din.domain.EndpointConfiguration;
import net.solarnetwork.central.din.domain.TransformConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerAuthConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerControlConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerMeasurementConfiguration;
import net.solarnetwork.central.dnp3.domain.TrustedIssuerCertificate;
import net.solarnetwork.central.domain.HttpRequestInfo;
import net.solarnetwork.central.domain.LocationRequest;
import net.solarnetwork.central.domain.LocationRequestInfo;
import net.solarnetwork.central.domain.ObjectDatumStreamMetadataId;
import net.solarnetwork.central.domain.SolarLocation;
import net.solarnetwork.central.domain.SolarNode;
import net.solarnetwork.central.domain.SolarNodeMetadata;
import net.solarnetwork.central.domain.UserMetadataEntity;
import net.solarnetwork.central.inin.domain.TransformConfiguration.RequestTransformConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration.ResponseTransformConfiguration;
import net.solarnetwork.central.ocpp.domain.CentralAuthorization;
import net.solarnetwork.central.ocpp.domain.CentralChargePoint;
import net.solarnetwork.central.ocpp.domain.CentralChargePointConnector;
import net.solarnetwork.central.ocpp.domain.CentralSystemUser;
import net.solarnetwork.central.ocpp.domain.ChargePointSettings;
import net.solarnetwork.central.ocpp.domain.UserSettings;
import net.solarnetwork.central.oscp.domain.AssetConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityGroupConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityGroupSettings;
import net.solarnetwork.central.oscp.domain.CapacityOptimizerConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityProviderConfiguration;
import net.solarnetwork.central.reg.web.NewNodeController;
import net.solarnetwork.central.reg.web.api.v1.AccountController;
import net.solarnetwork.central.reg.web.api.v1.AccountRegistrationController;
import net.solarnetwork.central.reg.web.api.v1.AuthenticationController;
import net.solarnetwork.central.reg.web.api.v1.BillingController;
import net.solarnetwork.central.reg.web.api.v1.BillingSystemController;
import net.solarnetwork.central.reg.web.api.v1.ConfigurationController;
import net.solarnetwork.central.reg.web.api.v1.DatumAuxiliaryController;
import net.solarnetwork.central.reg.web.api.v1.DatumExpireController;
import net.solarnetwork.central.reg.web.api.v1.DatumExportController;
import net.solarnetwork.central.reg.web.api.v1.DatumImportController;
import net.solarnetwork.central.reg.web.api.v1.DatumInsightController;
import net.solarnetwork.central.reg.web.api.v1.DatumMaintenanceController;
import net.solarnetwork.central.reg.web.api.v1.DatumMetadataController;
import net.solarnetwork.central.reg.web.api.v1.DatumStreamAliasController;
import net.solarnetwork.central.reg.web.api.v1.DatumStreamMetadataController;
import net.solarnetwork.central.reg.web.api.v1.LocationMetadataController;
import net.solarnetwork.central.reg.web.api.v1.NodeInstructionController;
import net.solarnetwork.central.reg.web.api.v1.NodeMetadataController;
import net.solarnetwork.central.reg.web.api.v1.NodesController;
import net.solarnetwork.central.reg.web.api.v1.UserAuthTokenController;
import net.solarnetwork.central.reg.web.api.v1.UserCloudIntegrationsController;
import net.solarnetwork.central.reg.web.api.v1.UserCloudIntegrationsControlsController;
import net.solarnetwork.central.reg.web.api.v1.UserCloudIntegrationsOAuthController;
import net.solarnetwork.central.reg.web.api.v1.UserDatumInputController;
import net.solarnetwork.central.reg.web.api.v1.UserDnp3Controller;
import net.solarnetwork.central.reg.web.api.v1.UserEventController;
import net.solarnetwork.central.reg.web.api.v1.UserFluxSettingsController;
import net.solarnetwork.central.reg.web.api.v1.UserInstructionInputController;
import net.solarnetwork.central.reg.web.api.v1.UserMetadataController;
import net.solarnetwork.central.reg.web.api.v1.UserNodeInstructionsController;
import net.solarnetwork.central.reg.web.api.v1.UserOcppController;
import net.solarnetwork.central.reg.web.api.v1.UserOscpController;
import net.solarnetwork.central.reg.web.api.v1.UserSecretsController;
import net.solarnetwork.central.reg.web.domain.DatumExportProperties;
import net.solarnetwork.central.reg.web.domain.DatumInsightOverallStatistics;
import net.solarnetwork.central.reg.web.domain.GeneralMetadataResponse;
import net.solarnetwork.central.reg.web.domain.LocalizedServiceInfoResponse;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.UserDataConfigurationInput;
import net.solarnetwork.central.reg.web.domain.UserDatumExportConfigurationInput;
import net.solarnetwork.central.reg.web.domain.UserDatumExportDateInput;
import net.solarnetwork.central.reg.web.domain.UserDestinationConfigurationInput;
import net.solarnetwork.central.reg.web.domain.UserOutputConfigurationInput;
import net.solarnetwork.central.reg.web.domain.account.AccountInfoResponse;
import net.solarnetwork.central.reg.web.domain.account.LinkedAccountResponse;
import net.solarnetwork.central.reg.web.domain.billing.BillingSystemInfoResponse;
import net.solarnetwork.central.reg.web.domain.billing.ConsolidatedInvoicePreviewStatusResponse;
import net.solarnetwork.central.reg.web.domain.billing.CostTiersResponse;
import net.solarnetwork.central.reg.web.domain.billing.InvoicePreviewStatusResponse;
import net.solarnetwork.central.reg.web.domain.billing.InvoiceResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudAuthorizationRequestResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudControlResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDataValueResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumResultsResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumStreamDefaultSettingsResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumStreamMappingResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumStreamPollTaskResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumStreamPropertyResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumStreamRakeTaskResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumStreamResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumStreamSettingsResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudIntegrationResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudIntegrationSettingsResponse;
import net.solarnetwork.central.reg.web.domain.datum.DatumAuxiliaryResponse;
import net.solarnetwork.central.reg.web.domain.datum.DatumInsightStatisticsResponse;
import net.solarnetwork.central.reg.web.domain.datum.StaleAggregateDatumResponse;
import net.solarnetwork.central.reg.web.domain.din.DatumInputCredentialResponse;
import net.solarnetwork.central.reg.web.domain.din.DatumInputEndpointAuthorizationResponse;
import net.solarnetwork.central.reg.web.domain.din.DatumInputEndpointResponse;
import net.solarnetwork.central.reg.web.domain.din.DatumInputTransformPreviewResponse;
import net.solarnetwork.central.reg.web.domain.din.DatumInputTransformResponse;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerAuthorizationResponse;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerControlResponse;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerDataPointsResponse;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerMeasurementResponse;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerResponse;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3TrustedIssuerCertificateResponse;
import net.solarnetwork.central.reg.web.domain.expire.DatumDeleteJobResponse;
import net.solarnetwork.central.reg.web.domain.expire.DatumExpirePolicyResponse;
import net.solarnetwork.central.reg.web.domain.expire.DatumIdResponse;
import net.solarnetwork.central.reg.web.domain.expire.DatumRecordCountsResponse;
import net.solarnetwork.central.reg.web.domain.export.DatumExportConfigurationInput;
import net.solarnetwork.central.reg.web.domain.export.DatumExportConfigurationResponse;
import net.solarnetwork.central.reg.web.domain.export.DatumExportDataConfigurationInput;
import net.solarnetwork.central.reg.web.domain.export.DatumExportDataConfigurationResponse;
import net.solarnetwork.central.reg.web.domain.export.DatumExportDateInput;
import net.solarnetwork.central.reg.web.domain.export.DatumExportDestinationConfigurationInput;
import net.solarnetwork.central.reg.web.domain.export.DatumExportDestinationConfigurationResponse;
import net.solarnetwork.central.reg.web.domain.export.DatumExportOutputConfigurationInput;
import net.solarnetwork.central.reg.web.domain.export.DatumExportOutputConfigurationResponse;
import net.solarnetwork.central.reg.web.domain.flux.FluxAggregatePublishSettingsResponse;
import net.solarnetwork.central.reg.web.domain.flux.FluxDefaultAggregatePublishSettingsResponse;
import net.solarnetwork.central.reg.web.domain.imp.DatumImportPreviewDatumResponse;
import net.solarnetwork.central.reg.web.domain.imp.DatumImportReceiptResponse;
import net.solarnetwork.central.reg.web.domain.inin.InstructionInputCredentialResponse;
import net.solarnetwork.central.reg.web.domain.inin.InstructionInputEndpointAuthorizationResponse;
import net.solarnetwork.central.reg.web.domain.inin.InstructionInputEndpointResponse;
import net.solarnetwork.central.reg.web.domain.inin.InstructionInputPreviewResponse;
import net.solarnetwork.central.reg.web.domain.inin.InstructionInputRequestTransformResponse;
import net.solarnetwork.central.reg.web.domain.inin.InstructionInputResponseTransformResponse;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionTaskInput;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionTaskResponse;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionTaskSimulationResponse;
import net.solarnetwork.central.reg.web.domain.instruction.InstructionTaskStateInput;
import net.solarnetwork.central.reg.web.domain.location.LocationRequestInfoInput;
import net.solarnetwork.central.reg.web.domain.location.LocationRequestResponse;
import net.solarnetwork.central.reg.web.domain.node.SolarLocationResponse;
import net.solarnetwork.central.reg.web.domain.node.SolarNodeResponse;
import net.solarnetwork.central.reg.web.domain.node.UserNodeCertificateResponse;
import net.solarnetwork.central.reg.web.domain.node.UserNodeConfirmationResponse;
import net.solarnetwork.central.reg.web.domain.node.UserNodeInfoResponse;
import net.solarnetwork.central.reg.web.domain.node.UserNodeResponse;
import net.solarnetwork.central.reg.web.domain.node.UserNodeTransferResponse;
import net.solarnetwork.central.reg.web.domain.node.UserResponse;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppAuthorizationResponse;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppChargerResponse;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppChargerSettingsResponse;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppConnectorResponse;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppCredentialResponse;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppSessionResponse;
import net.solarnetwork.central.reg.web.domain.ocpp.OcppSettingsResponse;
import net.solarnetwork.central.reg.web.domain.oscp.OscpAssetResponse;
import net.solarnetwork.central.reg.web.domain.oscp.OscpCapacityGroupResponse;
import net.solarnetwork.central.reg.web.domain.oscp.OscpCapacityGroupSettingsResponse;
import net.solarnetwork.central.reg.web.domain.oscp.OscpSettingsResponse;
import net.solarnetwork.central.reg.web.domain.oscp.OscpSystemResponse;
import net.solarnetwork.central.reg.web.domain.secret.UserKeyPairResponse;
import net.solarnetwork.central.reg.web.domain.secret.UserSecretResponse;
import net.solarnetwork.central.reg.web.domain.stream.DatumStreamAliasGrantResponse;
import net.solarnetwork.central.reg.web.domain.stream.DatumStreamAliasGrantStreamResponse;
import net.solarnetwork.central.reg.web.domain.stream.DatumStreamAliasResponse;
import net.solarnetwork.central.reg.web.domain.token.GeneratedSecurityTokenResponse;
import net.solarnetwork.central.reg.web.domain.token.SecurityPolicyResponse;
import net.solarnetwork.central.reg.web.domain.token.SecurityTokenResponse;
import net.solarnetwork.central.user.account.domain.SnAccountInfo;
import net.solarnetwork.central.user.account.domain.SnLinkedAccountInfo;
import net.solarnetwork.central.user.billing.domain.BillingSystemInfo;
import net.solarnetwork.central.user.billing.domain.ConsolidatedInvoicePreviewStatus;
import net.solarnetwork.central.user.billing.domain.Invoice;
import net.solarnetwork.central.user.billing.domain.InvoicePreviewStatus;
import net.solarnetwork.central.user.billing.domain.NamedCostTiers;
import net.solarnetwork.central.user.datum.expire.domain.DataConfiguration;
import net.solarnetwork.central.user.datum.expire.domain.DatumDeleteJobInfo;
import net.solarnetwork.central.user.datum.flux.domain.UserFluxAggregatePublishConfiguration;
import net.solarnetwork.central.user.datum.flux.domain.UserFluxDefaultAggregatePublishConfiguration;
import net.solarnetwork.central.user.din.domain.TransformOutput;
import net.solarnetwork.central.user.dnp3.domain.ServerConfigurations;
import net.solarnetwork.central.user.domain.GeneratedUserAuthToken;
import net.solarnetwork.central.user.domain.User;
import net.solarnetwork.central.user.domain.UserAuthToken;
import net.solarnetwork.central.user.domain.UserKeyPair;
import net.solarnetwork.central.user.domain.UserNode;
import net.solarnetwork.central.user.domain.UserNodeCertificate;
import net.solarnetwork.central.user.domain.UserNodeConfirmation;
import net.solarnetwork.central.user.domain.UserNodeInfo;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskEntity;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskEntityInput;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskSimulationOutput;
import net.solarnetwork.central.user.domain.UserNodeInstructionTaskStateInput;
import net.solarnetwork.central.user.domain.UserNodeTransfer;
import net.solarnetwork.central.user.domain.UserSecret;
import net.solarnetwork.central.web.SwaggerUtils;
import net.solarnetwork.central.web.domain.DatumStreamMetadataIdResponse;
import net.solarnetwork.central.web.domain.DatumStreamMetadataResponse;
import net.solarnetwork.central.web.domain.LocationSourceMetadataResponse;
import net.solarnetwork.central.web.domain.NodeMetadataResponse;
import net.solarnetwork.central.web.domain.NodeSourceMetadataResponse;
import net.solarnetwork.central.web.domain.UserMetadataResponse;
import net.solarnetwork.central.web.support.IterableModelConverter;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;
import net.solarnetwork.ocpp.domain.ChargeSession;

/**
 * Configuration for Springdoc OpenAPI v3 generation.
 *
 * <p>
 * Springdoc runs in the tests only, where it generates the OpenAPI document at
 * {@code /api-docs/generated} (set in the tests'
 * {@code config/application.yml}), from the API paths only: the {@code /api/**}
 * paths, not the paths of the browser UI. {@code WebConfig_OpenApiDocsTests}
 * keeps the copy the app serves,
 * {@code src/main/resources/openapi/api-docs.json}, the same as that document.
 * </p>
 *
 * <p>
 * The document includes only the controllers in
 * {@link #DOCUMENTED_CONTROLLERS}, so it grows a controller at a time as each
 * one's documentation is reviewed.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
@Configuration
public class SpringdocConfig {

	/**
	 * The media types the API methods can respond with, in order of preference.
	 *
	 * <p>
	 * Methods that support a different set declare their own. CSV is left out,
	 * because only some methods give readable CSV: those add it with the
	 * {@link SwaggerUtils#RESPONSE_MEDIA_TYPES_EXTENSION} extension.
	 * </p>
	 */
	public static final List<String> RESPONSE_MEDIA_TYPES = List.of(MediaType.APPLICATION_JSON_VALUE,
			MediaType.APPLICATION_CBOR_VALUE, MediaType.TEXT_XML_VALUE);

	/**
	 * The path of the API methods, under the context path.
	 *
	 * <p>
	 * The methods are under the {@code sec} and {@code pub} paths below it.
	 * </p>
	 */
	public static final String API_BASE_PATH = "/api/v1";

	/**
	 * The controllers whose API methods are documented.
	 *
	 * <p>
	 * Each controller is added once its documentation has been reviewed. The
	 * methods of other controllers are left out of the document.
	 * </p>
	 */
	public static final Set<Class<?>> DOCUMENTED_CONTROLLERS = Set.of(AccountController.class,
			AccountRegistrationController.class, AuthenticationController.class, BillingController.class,
			BillingSystemController.class, ConfigurationController.class, DatumAuxiliaryController.class,
			DatumExpireController.class, DatumExportController.class, DatumImportController.class,
			DatumInsightController.class, DatumMaintenanceController.class,
			DatumMetadataController.class, DatumStreamAliasController.class,
			DatumStreamMetadataController.class, LocationMetadataController.class,
			NewNodeController.class, NodeInstructionController.class, NodeMetadataController.class,
			NodesController.class, UserAuthTokenController.class, UserCloudIntegrationsController.class,
			UserCloudIntegrationsControlsController.class, UserCloudIntegrationsOAuthController.class,
			UserDatumInputController.class, UserDnp3Controller.class, UserEventController.class,
			UserFluxSettingsController.class, UserInstructionInputController.class,
			UserMetadataController.class, UserNodeInstructionsController.class, UserOcppController.class,
			UserOscpController.class, UserSecretsController.class);

	/**
	 * The paths that are a second form of another path, as a mapping of alias
	 * to the path documented in its place.
	 *
	 * <p>
	 * An alias is a second spelling of the path, or takes one of its path
	 * variables as a request parameter.
	 * </p>
	 *
	 * @since 1.1
	 */
	// @formatter:off
	public static final Map<String, String> ALIAS_PATHS = Map.of(
			"/api/v1/pub/location/meta/query", "/api/v1/pub/location/meta",
			"/api/v1/sec/datum/maint/agg/mark-stale", "/api/v1/sec/datum/maint/agg/stale",
			"/api/v1/sec/datum/stream/meta/node", "/api/v1/sec/datum/stream/meta/node/{streamId}",
			"/api/v1/sec/location/meta/query", "/api/v1/sec/location/meta",
			"/api/v1/sec/user/c2c/integrations/{integrationId}/datum-data-values",
			"/api/v1/sec/user/c2c/integrations/{integrationId}/data-values",
			"/api/v1/sec/user/meta", "/api/v1/sec/users/meta");
	// @formatter:on

	/**
	 * The domain types documented by API-only types, as a mapping of domain
	 * type to API type.
	 *
	 * <p>
	 * Each domain type is documented as its API type wherever it appears: as a
	 * request body, as response data, or in a list or page of results.
	 * </p>
	 */
	// @formatter:off
	public static final Map<Class<?>, Class<?>> API_TYPES = Map.ofEntries(
			entry(SnAccountInfo.class, AccountInfoResponse.class),
			entry(SnLinkedAccountInfo.class, LinkedAccountResponse.class),
			entry(BillingSystemInfo.class, BillingSystemInfoResponse.class),
			entry(NamedCostTiers.class, CostTiersResponse.class),
			entry(Invoice.class, InvoiceResponse.class),
			entry(InvoicePreviewStatus.class, InvoicePreviewStatusResponse.class),
			entry(ConsolidatedInvoicePreviewStatus.class,
				ConsolidatedInvoicePreviewStatusResponse.class),
			entry(DatumInsightOverallStatistics.class, DatumInsightStatisticsResponse.class),
			entry(UserAuthToken.class, SecurityTokenResponse.class),
			entry(GeneratedUserAuthToken.class, GeneratedSecurityTokenResponse.class),
			entry(SecurityPolicy.class, SecurityPolicyResponse.class),
			entry(UserKeyPair.class, UserKeyPairResponse.class),
			entry(UserSecret.class, UserSecretResponse.class),
			entry(UserFluxDefaultAggregatePublishConfiguration.class,
				FluxDefaultAggregatePublishSettingsResponse.class),
			entry(UserFluxAggregatePublishConfiguration.class,
				FluxAggregatePublishSettingsResponse.class),
			entry(DataConfiguration.class, DatumExpirePolicyResponse.class),
			entry(DatumDeleteJobInfo.class, DatumDeleteJobResponse.class),
			entry(DatumRecordCounts.class, DatumRecordCountsResponse.class),
			entry(ObjectDatumId.class, DatumIdResponse.class),
			entry(DatumExportProperties.class, DatumExportConfigurationResponse.class),
			entry(UserDatumExportConfigurationInput.class, DatumExportConfigurationInput.class),
			entry(UserDatumExportDateInput.class, DatumExportDateInput.class),
			entry(net.solarnetwork.central.datum.export.domain.DataConfiguration.class,
				DatumExportDataConfigurationResponse.class),
			entry(UserDataConfigurationInput.class, DatumExportDataConfigurationInput.class),
			entry(DestinationConfiguration.class, DatumExportDestinationConfigurationResponse.class),
			entry(UserDestinationConfigurationInput.class,
				DatumExportDestinationConfigurationInput.class),
			entry(OutputConfiguration.class, DatumExportOutputConfigurationResponse.class),
			entry(UserOutputConfigurationInput.class, DatumExportOutputConfigurationInput.class),
			entry(CredentialConfiguration.class, DatumInputCredentialResponse.class),
			entry(TransformConfiguration.class, DatumInputTransformResponse.class),
			entry(EndpointConfiguration.class, DatumInputEndpointResponse.class),
			entry(EndpointAuthConfiguration.class, DatumInputEndpointAuthorizationResponse.class),
			entry(TransformOutput.class, DatumInputTransformPreviewResponse.class),
			entry(net.solarnetwork.central.inin.domain.CredentialConfiguration.class,
				InstructionInputCredentialResponse.class),
			entry(RequestTransformConfiguration.class,
				InstructionInputRequestTransformResponse.class),
			entry(ResponseTransformConfiguration.class,
				InstructionInputResponseTransformResponse.class),
			entry(net.solarnetwork.central.inin.domain.EndpointConfiguration.class,
				InstructionInputEndpointResponse.class),
			entry(net.solarnetwork.central.inin.domain.EndpointAuthConfiguration.class,
				InstructionInputEndpointAuthorizationResponse.class),
			entry(net.solarnetwork.central.user.inin.domain.TransformOutput.class,
				InstructionInputPreviewResponse.class),
			entry(CentralAuthorization.class, OcppAuthorizationResponse.class),
			entry(CentralChargePoint.class, OcppChargerResponse.class),
			entry(CentralChargePointConnector.class, OcppConnectorResponse.class),
			entry(CentralSystemUser.class, OcppCredentialResponse.class),
			entry(ChargePointSettings.class, OcppChargerSettingsResponse.class),
			entry(ChargeSession.class, OcppSessionResponse.class),
			entry(UserSettings.class, OcppSettingsResponse.class),
			entry(ServerAuthConfiguration.class, Dnp3ServerAuthorizationResponse.class),
			entry(ServerConfiguration.class, Dnp3ServerResponse.class),
			entry(ServerConfigurations.class, Dnp3ServerDataPointsResponse.class),
			entry(ServerControlConfiguration.class, Dnp3ServerControlResponse.class),
			entry(ServerMeasurementConfiguration.class, Dnp3ServerMeasurementResponse.class),
			entry(TrustedIssuerCertificate.class, Dnp3TrustedIssuerCertificateResponse.class),
			entry(AssetConfiguration.class, OscpAssetResponse.class),
			entry(CapacityGroupConfiguration.class, OscpCapacityGroupResponse.class),
			entry(CapacityGroupSettings.class, OscpCapacityGroupSettingsResponse.class),
			entry(CapacityOptimizerConfiguration.class, OscpSystemResponse.class),
			entry(CapacityProviderConfiguration.class, OscpSystemResponse.class),
			entry(net.solarnetwork.central.oscp.domain.UserSettings.class, OscpSettingsResponse.class),
			entry(CloudIntegrationConfiguration.class, CloudIntegrationResponse.class),
			entry(CloudDatumStreamMappingConfiguration.class, CloudDatumStreamMappingResponse.class),
			entry(CloudDatumStreamPropertyConfiguration.class, CloudDatumStreamPropertyResponse.class),
			entry(CloudDatumStreamConfiguration.class, CloudDatumStreamResponse.class),
			entry(CloudDatumStreamSettings.class, CloudDatumStreamDefaultSettingsResponse.class),
			entry(CloudDatumStreamSettingsEntity.class, CloudDatumStreamSettingsResponse.class),
			entry(UserSettingsEntity.class, CloudIntegrationSettingsResponse.class),
			entry(CloudDatumStreamPollTaskEntity.class, CloudDatumStreamPollTaskResponse.class),
			entry(CloudDatumStreamRakeTaskEntity.class, CloudDatumStreamRakeTaskResponse.class),
			entry(CloudControlConfiguration.class, CloudControlResponse.class),
			entry(CloudDataValue.class, CloudDataValueResponse.class),
			entry(CloudDatumStreamQueryResult.class, CloudDatumResultsResponse.class),
			entry(Datum.class, CloudDatumResponse.class),
			entry(HttpRequestInfo.class, CloudAuthorizationRequestResponse.class),
			entry(DatumImportReceipt.class, DatumImportReceiptResponse.class),
			entry(GeneralNodeDatumComponents.class, DatumImportPreviewDatumResponse.class),
			entry(LocalizedServiceInfo.class, LocalizedServiceInfoResponse.class),
			entry(GeneralDatumMetadata.class, GeneralMetadataResponse.class),
			entry(GeneralLocationDatumMetadataFilterMatch.class, LocationSourceMetadataResponse.class),
			entry(GeneralNodeDatumAuxiliary.class, DatumAuxiliaryResponse.class),
			entry(GeneralNodeDatumMetadataFilterMatch.class, NodeSourceMetadataResponse.class),
			entry(LocationRequest.class, LocationRequestResponse.class),
			entry(LocationRequestInfo.class, LocationRequestInfoInput.class),
			entry(ObjectDatumStreamAliasEntity.class, DatumStreamAliasResponse.class),
			entry(ObjectDatumStreamAliasGrantEntity.class, DatumStreamAliasGrantResponse.class),
			entry(ObjectDatumStreamAliasGrantStream.class, DatumStreamAliasGrantStreamResponse.class),
			entry(ObjectDatumStreamMetadata.class, DatumStreamMetadataResponse.class),
			entry(ObjectDatumStreamMetadataId.class, DatumStreamMetadataIdResponse.class),
			entry(SolarLocation.class, SolarLocationResponse.class),
			entry(SolarNode.class, SolarNodeResponse.class),
			entry(SolarNodeMetadata.class, NodeMetadataResponse.class),
			entry(StaleAggregateDatum.class, StaleAggregateDatumResponse.class),
			entry(User.class, UserResponse.class),
			entry(UserMetadataEntity.class, UserMetadataResponse.class),
			entry(UserNode.class, UserNodeResponse.class),
			entry(UserNodeCertificate.class, UserNodeCertificateResponse.class),
			entry(UserNodeConfirmation.class, UserNodeConfirmationResponse.class),
			entry(UserNodeInfo.class, UserNodeInfoResponse.class),
			entry(UserNodeInstructionTaskEntity.class, InstructionTaskResponse.class),
			entry(UserNodeInstructionTaskEntityInput.class, InstructionTaskInput.class),
			entry(UserNodeInstructionTaskSimulationOutput.class,
				InstructionTaskSimulationResponse.class),
			entry(UserNodeInstructionTaskStateInput.class, InstructionTaskStateInput.class),
			entry(UserNodeTransfer.class, UserNodeTransferResponse.class));
	// @formatter:on

	static {
		API_TYPES.forEach((domain, api) -> SpringDocUtils.getConfig().replaceWithClass(domain, api));
	}

	@Bean
	public OpenAPI customOpenAPI(@Value("${app.meta.api-version}") String appApiVersion) {
		// @formatter:off
	    return new OpenAPI()
	        .info(new Info()
	            .title("SolarUser Application")
	            .description(UserApiDocs.API_DESCRIPTION)
	            .version(appApiVersion)
	            .termsOfService("https://solarnetwork.net/legal.html"))
	        .externalDocs(new ExternalDocumentation()
	            .description("SolarUser API")
	            .url(UserApiDocs.USER_API_URL));
	    // @formatter:on
	}

	/**
	 * Include only the methods of the {@link #DOCUMENTED_CONTROLLERS}.
	 *
	 * @return the filter
	 */
	@Bean
	public GlobalOpenApiMethodFilter documentedControllersMethodFilter() {
		return (method) -> DOCUMENTED_CONTROLLERS.contains(method.getDeclaringClass());
	}

	/**
	 * Resolve {@code Iterable} types, such as the results of
	 * {@link FilterResults}, as arrays of their item type.
	 *
	 * <p>
	 * Springdoc registers {@code ModelConverter} beans with swagger-core.
	 * </p>
	 *
	 * @return the converter
	 */
	@Bean
	public IterableModelConverter iterableModelConverter() {
		return new IterableModelConverter();
	}

	/**
	 * Resolve generic types of the {@link #API_TYPES}, such as
	 * {@code Result<T>}, with the API type as their argument.
	 *
	 * @return the converter
	 */
	@Bean
	public ApiTypeModelConverter apiTypeModelConverter() {
		return new ApiTypeModelConverter(API_TYPES);
	}

	/**
	 * Customize the paths, parameters, responses and security of the document,
	 * for use by clients such as API explorer sites.
	 *
	 * <p>
	 * The steps run in a fixed order, as Springdoc does not order customizers:
	 * </p>
	 *
	 * <ol>
	 * <li>remove the trailing-slash copies of paths</li>
	 * <li>remove the {@link #ALIAS_PATHS}</li>
	 * <li>write the {@link #FORMAT_EXTENSION_PATHS}, such as
	 * {@code /associate.*}, with a {@code format} path parameter instead</li>
	 * <li>remove header parameters like {@code Accept} that clients cannot
	 * use</li>
	 * <li>explode object query parameters, like {@code criteria}, into one
	 * parameter per property</li>
	 * <li>replace wildcard response media types with
	 * {@link #RESPONSE_MEDIA_TYPES}, plus any an operation adds</li>
	 * <li>describe the error responses, with one error schema</li>
	 * <li>replace the error responses of the paths outside
	 * {@link #API_BASE_PATH} with a {@code 403} response with no body, as the
	 * API's error handling does not cover their controllers</li>
	 * <li>declare the SolarNetwork security token security scheme, and require
	 * it on every operation of a {@code /sec/} path</li>
	 * <li>document each pair of {@code /sec/} and {@code /pub/} paths once,
	 * under a server URL with an {@code access} variable to choose between
	 * them</li>
	 * <li>write the examples of string properties as text, as swagger-core
	 * turns an example that is JSON text into a JSON object</li>
	 * <li>rename the generic envelope schemas, such as
	 * {@code ResultFilterResultsUserAuthTokenString}, after the type of their
	 * data, such as {@code UserAuthTokenPagedListResult}</li>
	 * <li>sort the tags and paths</li>
	 * </ol>
	 *
	 * @param contextPath
	 *        the servlet context path, which becomes the start of the
	 *        document's relative server URL
	 * @return the customizer
	 */
	@Bean
	public OpenApiCustomizer apiCustomizer(
			@Value("${server.servlet.context-path:}") String contextPath) {
		return (api) -> {
			SwaggerUtils.removeTrailingSlashPaths(api);
			SwaggerUtils.removeAliasPaths(api, ALIAS_PATHS);
			formatExtensionPaths(api);
			SwaggerUtils.removeIgnoredHeaderParameters(api);
			SwaggerUtils.explodeObjectQueryParameters(api);
			SwaggerUtils.replaceWildcardResponseMediaTypes(api, RESPONSE_MEDIA_TYPES);
			SwaggerUtils.describeErrorResponses(api);
			describeNonApiErrorResponses(api);
			SwaggerUtils.addTokenSecurity(api);
			SwaggerUtils.mergeAccessPaths(api, contextPath, API_BASE_PATH);
			stringExamplesAsText(api);
			SwaggerUtils.renameEnvelopeSchemas(api);
			sortTagsAndPaths(api);
		};
	}

	/**
	 * The name of the path parameter that stands for a {@code .*} extension
	 * pattern.
	 */
	public static final String FORMAT_PATH_PARAMETER = "format";

	/**
	 * The paths that end with a {@code .*} extension pattern, which chooses the
	 * response format, with the extensions each accepts.
	 */
	public static final Map<String, List<String>> FORMAT_EXTENSION_PATHS = Map.of("/associate.*",
			List.of("json", "xml"));

	/**
	 * Write each of the {@link #FORMAT_EXTENSION_PATHS}, such as
	 * {@code /associate.*}, as {@code /associate.{format}}, with a
	 * {@link #FORMAT_PATH_PARAMETER} path parameter on each of its operations.
	 *
	 * <p>
	 * Springdoc drops path parameters that are not in the path, so an operation
	 * cannot declare this one itself.
	 * </p>
	 *
	 * @param api
	 *        the API to update
	 */
	private static void formatExtensionPaths(OpenAPI api) {
		final Paths paths = api.getPaths();
		if ( paths == null ) {
			return;
		}
		final Map<String, PathItem> result = new LinkedHashMap<>(paths.size());
		for ( Entry<String, PathItem> e : paths.entrySet() ) {
			String path = e.getKey();
			final List<String> formats = FORMAT_EXTENSION_PATHS.get(path);
			if ( formats != null ) {
				path = path.substring(0, path.length() - 1) + '{' + FORMAT_PATH_PARAMETER + '}';
				for ( Operation op : e.getValue().readOperations() ) {
					// @formatter:off
					op.addParametersItem(new Parameter()
							.name(FORMAT_PATH_PARAMETER)
							.in("path")
							.required(true)
							.description("The response format, which the path's extension chooses.")
							.schema(new StringSchema()._enum(formats)));
					// @formatter:on
				}
			}
			result.put(path, e.getValue());
		}
		paths.clear();
		paths.putAll(result);
	}

	/**
	 * Replace the error responses of the operations outside the
	 * {@link #API_BASE_PATH} with a {@code 403} response with no body.
	 *
	 * <p>
	 * The API's error handling, which gives the error responses described for
	 * every operation, does not cover the controllers of these paths.
	 * </p>
	 *
	 * @param api
	 *        the API to update
	 */
	private static void describeNonApiErrorResponses(OpenAPI api) {
		final Paths paths = api.getPaths();
		if ( paths == null ) {
			return;
		}
		for ( Entry<String, PathItem> e : paths.entrySet() ) {
			if ( e.getKey().startsWith(API_BASE_PATH + '/') ) {
				continue;
			}
			for ( Operation op : e.getValue().readOperations() ) {
				if ( op.getResponses() == null ) {
					continue;
				}
				op.getResponses().keySet()
						.removeIf(code -> code.startsWith("4") || code.startsWith("5"));
				op.getResponses().addApiResponse("403", new ApiResponse().description("""
						The request was refused, as the description explains. The response has no
						body."""));
			}
		}
	}

	/**
	 * Write the examples of string properties as text.
	 *
	 * <p>
	 * A form field can hold JSON text, but swagger-core parses an example that
	 * is JSON text, so the document would have a JSON object as the example of
	 * a string.
	 * </p>
	 *
	 * @param api
	 *        the API to update
	 */
	@SuppressWarnings("rawtypes")
	private static void stringExamplesAsText(OpenAPI api) {
		if ( api.getComponents() == null || api.getComponents().getSchemas() == null ) {
			return;
		}
		for ( Schema<?> schema : api.getComponents().getSchemas().values() ) {
			if ( schema.getProperties() == null ) {
				continue;
			}
			for ( Schema prop : schema.getProperties().values() ) {
				final Object example = prop.getExample();
				if ( example != null && !(example instanceof String) && prop.getTypes() != null
						&& prop.getTypes().contains("string") ) {
					prop.setExample(example.toString());
				}
			}
		}
	}

	private static void sortTagsAndPaths(OpenAPI api) {
		if ( api.getTags() != null ) {
			api.setTags(api.getTags().stream().sorted(new SwaggerUtils.ApiTagSorter()).toList());
		}
		if ( api.getPaths() != null ) {
			api.setPaths(api.getPaths().entrySet().stream().sorted(new SwaggerUtils.PathsSorter())
					.collect(toMap(e -> e.getKey(), e -> e.getValue(), (l, _) -> l, Paths::new)));
		}
	}

}
