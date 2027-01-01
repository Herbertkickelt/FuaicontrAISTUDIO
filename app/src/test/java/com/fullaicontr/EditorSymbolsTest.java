package com.fullaicontr;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class EditorSymbolsTest {
    @Test public void findsOrderedTypesAndMethodsButNotCallsOrAbstractDeclarations() {
        List<EditorSymbols.Symbol> symbols = EditorSymbols.find(
                "public class Main {\n"
                        + "    void run() {\n"
                        + "        call();\n"
                        + "    }\n"
                        + "    int value();\n"
                        + "}\n"
                        + "interface Api {");
        assertEquals(3, symbols.size());
        assertEquals("Main", symbols.get(0).name);
        assertEquals(0, symbols.get(0).depth);
        assertEquals("run", symbols.get(1).name);
        assertEquals(1, symbols.get(1).depth);
        assertEquals("Api", symbols.get(2).name);
        assertEquals(7, symbols.get(2).line);
    }

    @Test public void returnsNoSymbolsForNullOrPlainText() {
        assertEquals(0, EditorSymbols.find(null).size());
        assertEquals(0, EditorSymbols.find("call();\nvalue = 1;").size());
    }

    @Test public void extractsKotlinPythonTypeScriptAndMarkdownOutlines() {
        List<EditorSymbols.Symbol> kt = EditorSymbols.findForFile("App.kt",
                "sealed class State {\n"
                        + "    val ready: Boolean = true\n"
                        + "    suspend fun loadData(id: String) {\n"
                        + "        val localIgnored = 1\n"
                        + "    }\n"
                        + "}\n"
                        + "object Registry {}\n");
        assertEquals(4, kt.size());
        assertEquals("class", kt.get(0).kind);
        assertEquals("State", kt.get(0).name);
        assertEquals("val", kt.get(1).kind);
        assertEquals("ready", kt.get(1).name);
        assertEquals("fun", kt.get(2).kind);
        assertEquals("loadData", kt.get(2).name);
        assertEquals("object", kt.get(3).kind);
        assertTrue(kt.get(2).label().startsWith("  Zeile "));

        List<EditorSymbols.Symbol> py = EditorSymbols.findForFile("worker.py",
                "class Runner:\n"
                        + "    async def execute(self):\n"
                        + "        return 1\n"
                        + "def helper():\n");
        assertEquals(3, py.size());
        assertEquals("Runner", py.get(0).name);
        assertEquals(0, py.get(0).depth);
        assertEquals("execute", py.get(1).name);
        assertEquals(1, py.get(1).depth);
        assertEquals("helper", py.get(2).name);

        List<EditorSymbols.Symbol> ts = EditorSymbols.findForFile("view.ts",
                "export interface Props {\n"
                        + "}\n"
                        + "export class Panel {\n"
                        + "    render() {\n"
                        + "        if (true) {\n"
                        + "        }\n"
                        + "    }\n"
                        + "}\n"
                        + "export const buildView = async (id: string) => {\n");
        assertEquals(4, ts.size());
        assertEquals("Props", ts.get(0).name);
        assertEquals("Panel", ts.get(1).name);
        assertEquals("render", ts.get(2).name);
        assertEquals("buildView", ts.get(3).name);

        List<EditorSymbols.Symbol> md = EditorSymbols.findForFile("README.md",
                "# Title\n## Details\nPlain text\n### Deep\n");
        assertEquals(3, md.size());
        assertEquals("h1", md.get(0).kind);
        assertEquals(0, md.get(0).depth);
        assertEquals("h2", md.get(1).kind);
        assertEquals(1, md.get(1).depth);
        assertEquals("Deep", md.get(2).name);
        assertEquals(2, md.get(2).depth);
    }
}
