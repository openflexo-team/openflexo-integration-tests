/**
 *
 * Copyright (c) 2026, Openflexo
 *
 * This file is part of OpenFlexo integration tests.
 *
 * Openflexo is dual-licensed under the European Union Public License (EUPL, either
 * version 1.1 of the License, or any later version ), which is available at
 * https://joinup.ec.europa.eu/software/page/eupl/licence-eupl
 * and the GNU General Public License (GPL, either version 3 of the License, or any
 * later version), which is available at http://www.gnu.org/licenses/gpl.html .
 *
 * You can redistribute it and/or modify under the terms of either of these licenses
 *
 * If you choose to redistribute it and/or modify under the terms of the GNU GPL, you
 * must include the following additional permission.
 *
 *          Additional permission under GNU GPL version 3 section 7
 *
 *          If you modify this Program, or any covered work, by linking or
 *          combining it with software containing parts covered by the terms
 *          of EPL 1.0, the licensors of this Program grant you additional permission
 *          to convey the resulting work. *
 *
 * This software is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE.
 *
 * See http://www.openflexo.org/license.html for details.
 *
 *
 * Please contact Openflexo (openflexo-contacts@openflexo.org)
 * or visit www.openflexo.org if you need additional information.
 *
 */

package org.openflexo.foundation.fml.momchallenge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.junit.Test;
import org.openflexo.foundation.fml.cli.CommandInterpreter;
import org.openflexo.foundation.fml.cli.command.FMLScript;
import org.openflexo.foundation.fml.cli.test.FMLScriptParserTestCase;
import org.openflexo.rm.ResourceLocator;
import org.openflexo.ta.csv.CSVTechnologyAdapter;
import org.openflexo.ta.json.JSONTechnologyAdapter;
import org.openflexo.technologyadapter.docx.DocXTechnologyAdapter;
import org.openflexo.technologyadapter.owl.OWLTechnologyAdapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Proves that what the federation SAVES is the v2 state of the challenge, in the formats of the tools: after the
 * scenario of {@code T4_RequirementViolated} (ES.1 + ES.2, one synchronization, save), each file of the workspace is
 * compared with the v2 artefact the organisers published, outside Openflexo:
 * <ul>
 * <li>catalogue.owl: the RDF graphs are isomorphic (Jena), so nothing but the thruster mass changed;</li>
 * <li>bom.json and comm-network.json: the JSON trees are equal, numbers compared as numbers (95 and 95.0 are the same
 * mass);</li>
 * <li>report.docx: the paragraphs have the same text.</li>
 * </ul>
 * requirements.csv is not written by the federation, so it is not compared.
 *
 * @author sylvain
 */
public class SavedArtefactsTest extends FMLScriptParserTestCase {

	static final String SCENARIO = "AutomatedTests/T4_RequirementViolated.fmlscript";

	@Test
	public void savedArtefactsAreTheV2OfTheChallenge() throws Exception {
		instanciateTestServiceManager(OWLTechnologyAdapter.class, JSONTechnologyAdapter.class, CSVTechnologyAdapter.class,
				DocXTechnologyAdapter.class);
		MomChallengeWorkspace workspace = new MomChallengeWorkspace(serviceManager);
		CommandInterpreter commandInterpreter = new CommandInterpreter(serviceManager, System.in, System.out, System.err, HOME_DIR);
		FMLScript script = parseFMLScript(ResourceLocator.locateResource(SCENARIO), commandInterpreter);
		checkFMLScript(SCENARIO, script);
		script.execute();

		assertIsomorphic(MomChallengeWorkspace.input("v2", "catalogue.owl"), workspace.working("catalogue.owl"));
		assertSameJson(MomChallengeWorkspace.input("v2", "bom.json"), workspace.working("bom.json"));
		assertSameJson(MomChallengeWorkspace.input("v2", "comm-network.json"), workspace.working("comm-network.json"));
		assertEquals(paragraphs(MomChallengeWorkspace.input("v2", "report.docx")), paragraphs(workspace.working("report.docx")));
		// The baseline differs from v2 on all four, so the comparisons above are not vacuous
		assertTrue(!paragraphs(MomChallengeWorkspace.input("v1", "report.docx")).equals(paragraphs(workspace.working("report.docx"))));
	}

	private static void assertIsomorphic(File expected, File actual) throws IOException {
		Model expectedModel = readRDF(expected);
		Model actualModel = readRDF(actual);
		assertEquals("Not the same number of triples in " + actual.getName(), expectedModel.size(), actualModel.size());
		assertTrue(actual.getName() + " is not the v2 catalogue", expectedModel.isIsomorphicWith(actualModel));
		assertTrue("The baseline catalogue should differ", !readRDF(MomChallengeWorkspace.input("v1", "catalogue.owl")).isIsomorphicWith(actualModel));
	}

	private static Model readRDF(File file) throws IOException {
		Model model = ModelFactory.createDefaultModel();
		try (InputStream in = new FileInputStream(file)) {
			model.read(in, null, "RDF/XML");
		}
		return model;
	}

	private static void assertSameJson(File expected, File actual) throws IOException {
		ObjectMapper mapper = new ObjectMapper();
		Object expectedTree = normalize(mapper.readTree(expected));
		Object actualTree = normalize(mapper.readTree(actual));
		assertEquals(actual.getName() + " is not the v2 one", expectedTree, actualTree);
	}

	/** A JSON tree as plain Java values: objects as sorted maps, arrays as lists, every number as a double */
	private static Object normalize(JsonNode node) {
		if (node.isObject()) {
			Map<String, Object> map = new TreeMap<>();
			for (Iterator<Map.Entry<String, JsonNode>> it = node.fields(); it.hasNext();) {
				Map.Entry<String, JsonNode> field = it.next();
				map.put(field.getKey(), normalize(field.getValue()));
			}
			return map;
		}
		if (node.isArray()) {
			List<Object> list = new ArrayList<>();
			for (JsonNode element : node) {
				list.add(normalize(element));
			}
			return list;
		}
		if (node.isNumber()) {
			return node.asDouble();
		}
		return node.asText();
	}

	/** The text of each paragraph of a .docx, read from its XML outside Openflexo */
	private static List<String> paragraphs(File docx) throws IOException {
		List<String> texts = new ArrayList<>();
		try (ZipFile zip = new ZipFile(docx)) {
			ZipEntry entry = zip.getEntry("word/document.xml");
			assertNotNull("No word/document.xml in " + docx, entry);
			String xml = new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8);
			Matcher paragraph = Pattern.compile("<w:p[ >].*?</w:p>", Pattern.DOTALL).matcher(xml);
			while (paragraph.find()) {
				StringBuilder text = new StringBuilder();
				Matcher run = Pattern.compile("<w:t(?: [^>]*)?>(.*?)</w:t>", Pattern.DOTALL).matcher(paragraph.group());
				while (run.find()) {
					text.append(run.group(1));
				}
				texts.add(text.toString().trim());
			}
		}
		return texts;
	}
}
