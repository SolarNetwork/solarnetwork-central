/* ==================================================================
 * SearchFilterUtilsTests.java - 23/09/2022 6:20:43 pm
 * 
 * Copyright 2022 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.support.test;

import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.validation.Errors;
import org.springframework.validation.ObjectError;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.support.SearchFilterUtils;
import net.solarnetwork.util.SearchFilter;

/**
 * Test cases for the {@link SearchFilterUtils} class.
 * 
 * @author matt
 * @version 1.2
 */
public class SearchFilterUtilsTests {

	@Test
	public void sqlJsonPath_simple() {
		// GIVEN
		SearchFilter f = SearchFilter.forLDAPSearchFilterString("(foo=bar)");

		// WHEN
		String result = SearchFilterUtils.toSqlJsonPath(f);

		// THEN
		assertThat("Simple path", result, is(equalTo("$ ? (@.foo == \"bar\")")));
	}

	@Test
	public void sqlJsonPath_simpleQuoted() {
		// GIVEN
		SearchFilter f = SearchFilter.forLDAPSearchFilterString("(foo=\"123\")");

		// WHEN
		String result = SearchFilterUtils.toSqlJsonPath(f);

		// THEN
		assertThat("Simple path with quoted value", result, is(equalTo("$ ? (@.foo == \"123\")")));
	}

	@Test
	public void sqlJsonPath_logicAnd() {
		// GIVEN
		SearchFilter f = SearchFilter.forLDAPSearchFilterString("(& (foo=bar) (bim>5))");

		// WHEN
		String result = SearchFilterUtils.toSqlJsonPath(f);

		// THEN
		assertThat("Simple path", result, is(equalTo("$ ? (@.foo == \"bar\" && @.bim > 5)")));
	}

	@Test
	public void sqlJsonPath_doubleNesting() {
		// GIVEN
		SearchFilter f = SearchFilter
				.forLDAPSearchFilterString("(& (foo=bar) (| (bim>5) (error<>1) ) )");

		// WHEN
		String result = SearchFilterUtils.toSqlJsonPath(f);

		// THEN
		assertThat("Double nested path", result, is(equalTo(
				"$ ? (@.foo == \"bar\" && (@.bim > 5 || exists (@.error ? (!exists (@ ? (@ == 1))))))")));
	}

	@Test
	public void sqlJsonPath_not() {
		// GIVEN
		SearchFilter f = SearchFilter.forLDAPSearchFilterString("(! (foo=bar) )");

		// WHEN
		String result = SearchFilterUtils.toSqlJsonPath(f);

		// THEN
		assertThat("Not path", result, is(equalTo("$ ? (!exists (@ ? (@.foo == \"bar\")))")));
	}

	@Test
	public void sqlJsonPath_notNested() {
		// GIVEN
		SearchFilter f = SearchFilter.forLDAPSearchFilterString("(& (! (foo=bar) )(bim>5))");

		// WHEN
		String result = SearchFilterUtils.toSqlJsonPath(f);

		// THEN
		assertThat("Not nested path", result,
				is(equalTo("$ ? (!exists (@ ? (@.foo == \"bar\")) && @.bim > 5)")));
	}

	@Test
	public void sqlJsonPath_complex() {
		// GIVEN
		SearchFilter f = SearchFilter.forLDAPSearchFilterString(
				"(& (foo=bar) (| (bam.pop~=whiz) (boo.boo>0) (! (bam.ding<=9))))");

		// WHEN
		String result = SearchFilterUtils.toSqlJsonPath(f);

		// THEN
		assertThat("Complex path", result, is(equalTo(
				"$ ? (@.foo == \"bar\" && (@.bam.pop like_regex \"whiz\" || @.boo.boo > 0 || !exists (@ ? (@.bam.ding <= 9))))")));
	}

	@Test
	public void sqlJsonPath_nestedMiddle() {
		// GIVEN
		SearchFilter f = SearchFilter.forLDAPSearchFilterString(
				"(& (foo=bar) (| (bam.pop~=whiz) (boo.boo>0) ) (bam.ding<=9))");

		// WHEN
		String result = SearchFilterUtils.toSqlJsonPath(f);

		// THEN
		assertThat("Complex path", result, is(equalTo(
				"$ ? (@.foo == \"bar\" && (@.bam.pop like_regex \"whiz\" || @.boo.boo > 0) && @.bam.ding <= 9)")));
	}

	@Test
	public void sqlJsonPath_notEqual() {
		// GIVEN
		SearchFilter f = SearchFilter
				.forLDAPSearchFilterString("(&(action=StartTransaction)(message.idTag!=nzbus0002))");

		// WHEN
		String result = SearchFilterUtils.toSqlJsonPath(f);

		// THEN
		assertThat("Invalid != path", result, is(equalTo(
				"$ ? (@.action == \"StartTransaction\" && exists (@.message.idTag ? (!exists (@ ? (@ == \"nzbus0002\")))))")));
	}

	@Test
	public void metadataFilterPathToSqlJsonPath_simple() {
		// GIVEN
		final String metadataPath = "foo";

		// WHEN
		String result = SearchFilterUtils.metadataFilterPathToSqlJsonPath(metadataPath);

		// THEN
		then(result).as("Simple path converted").isEqualTo("foo");
	}

	@Test
	public void metadataFilterPathToSqlJsonPath_nested() {
		// GIVEN
		final String metadataPath = "foo/bar";

		// WHEN
		String result = SearchFilterUtils.metadataFilterPathToSqlJsonPath(metadataPath);

		// THEN
		then(result).as("Nested path converted").isEqualTo("foo.bar");
	}

	@Test
	public void metadataFilterPathToSqlJsonPath_absolute() {
		// GIVEN
		final String metadataPath = "/foo";

		// WHEN
		String result = SearchFilterUtils.metadataFilterPathToSqlJsonPath(metadataPath);

		// THEN
		then(result).as("Absolute path converted").isEqualTo("foo");
	}

	@Test
	public void metadataFilterPathToSqlJsonPath_absoluteNested() {
		// GIVEN
		final String metadataPath = "/foo/bar";

		// WHEN
		String result = SearchFilterUtils.metadataFilterPathToSqlJsonPath(metadataPath);

		// THEN
		then(result).as("Absolute nested path converted").isEqualTo("foo.bar");
	}

	@Test
	public void sqlJsonPath_simpleMetadataPath() {
		// GIVEN
		SearchFilter f = SearchFilter.forLDAPSearchFilterString("(/m/foo=bar)");

		// WHEN
		String result = SearchFilterUtils.toSqlJsonPath(f);

		// THEN
		assertThat("Metadata path convereted to SQL JSON path", result,
				is(equalTo("$ ? (@.m.foo == \"bar\")")));
	}

	@ParameterizedTest
	@CsvSource(delimiter = ';', quoteCharacter = '`',
			textBlock = """
					# logic groups
					(!(&(a=1)(b=2)))               ; $ ? (!exists (@ ? (@.a == 1 && @.b == 2)))
					(!(|(a=1)(b=2)))               ; $ ? (!exists (@ ? (@.a == 1 || @.b == 2)))
					(!(!(a=1)))                    ; $ ? (!exists (@ ? (!exists (@ ? (@.a == 1)))))
					(!(a=1)(b=2))                  ; $ ? (!exists (@ ? (@.a == 1 && @.b == 2)))
					(&(|(a=1)(b=2))(c=3))          ; $ ? ((@.a == 1 || @.b == 2) && @.c == 3)
					(|(&(a=1)(b=2))(&(c=3)(d=4)))  ; $ ? ((@.a == 1 && @.b == 2) || (@.c == 3 && @.d == 4))
					(&(a=1)(!(|(b=2)(c=3)))(d=4))  ; $ ? (@.a == 1 && !exists (@ ? (@.b == 2 || @.c == 3)) && @.d == 4)
					(&(a=1)(|(b=2)(&(c=3)(d=4))))  ; $ ? (@.a == 1 && (@.b == 2 || (@.c == 3 && @.d == 4)))
					(&(a=1)(&(|(b=2)(c=3))))       ; $ ? (@.a == 1 && (@.b == 2 || @.c == 3))
					(&(|(a=1)(b=2)))               ; $ ? (@.a == 1 || @.b == 2)
					(!(&(|(a=1)(b=2))))            ; $ ? (!exists (@ ? (@.a == 1 || @.b == 2)))
					(&(a=1))                       ; $ ? (@.a == 1)
					# comparison operators
					(a=*)                          ; $ ? (exists (@.a))
					(!(a=*))                       ; $ ? (!exists (@ ? (exists (@.a))))
					(&(a=*)(b=1))                  ; $ ? (exists (@.a) && @.b == 1)
					(a=foo*)                       ; $ ? (@.a starts with "foo")
					(a=1*)                         ; $ ? (@.a starts with "1")
					(a=*o.o*)                      ; $ ? (@.a like_regex "o.o" flag "q")
					(a<>1)                         ; $ ? (exists (@.a ? (!exists (@ ? (@ == 1)))))
					(a!=x)                         ; $ ? (exists (@.a ? (!exists (@ ? (@ == "x")))))
					(a<>"1")                       ; $ ? (exists (@.a ? (!exists (@ ? (@ == "1")))))
					(!(a<>1))                      ; $ ? (!exists (@ ? (exists (@.a ? (!exists (@ ? (@ == 1)))))))
					(&(a<>1)(b=2))                 ; $ ? (exists (@.a ? (!exists (@ ? (@ == 1)))) && @.b == 2)
					# names
					(my-key=1)                     ; $ ? (@."my-key" == 1)
					(/pm/hours/M-F=x)              ; $ ? (@.pm.hours."M-F" == "x")
					(a.my-key.b=1)                 ; $ ? (@.a."my-key".b == 1)
					(my key=1)                     ; $ ? (@."my key" == 1)
					(1st=1)                        ; $ ? (@."1st" == 1)
					("my-key"=1)                   ; $ ? (@."my-key" == 1)
					(m/"a.b"=1)                    ; $ ? (@.m."a.b" == 1)
					(a"b=1)                        ; $ ? (@."a\\"b" == 1)
					(a\\b=1)                       ; $ ? (@."a\\\\b" == 1)
					(@=1)                          ; $ ? (@."@" == 1)
					(foo =1)                       ; $ ? (@.foo == 1)
					(/a//b/=1)                     ; $ ? (@.a.b == 1)
					(/=1)                          ; $ ? (@ == 1)
					(/**/foo=1)                    ; $ ? (@.**.foo == 1)
					(/pm/*/foo=1)                  ; $ ? (@.pm.*.foo == 1)
					(a[0].b[*]=1)                  ; $ ? (@.a[0].b[*] == 1)
					# values
					(a~=\\d+)                      ; $ ? (@.a like_regex "\\\\d+")
					(a=C:\\)                       ; $ ? (@.a == "C:\\\\")
					(a=\\")                        ; $ ? (@.a == "\\\\\\"")
					(a=say "hi")                   ; $ ? (@.a == "say \\"hi\\"")
					(a="hi)                        ; $ ? (@.a == "\\"hi")
					(a="\\d")                      ; $ ? (@.a == "\\\\d")
					(a=-5)                         ; $ ? (@.a == -5)
					(a="-5")                       ; $ ? (@.a == "-5")
					# booleans
					(a=true)                       ; $ ? (exists (@.a ? (@ == true || @ == "true")))
					(a=false)                      ; $ ? (exists (@.a ? (@ == false || @ == "false")))
					(a<>true)                      ; $ ? (exists (@.a ? (!exists (@ ? (@ == true || @ == "true")))))
					(a!=false)                     ; $ ? (exists (@.a ? (!exists (@ ? (@ == false || @ == "false")))))
					(!(a=true))                    ; $ ? (!exists (@ ? (exists (@.a ? (@ == true || @ == "true")))))
					(&(a.b=true)(c=1))             ; $ ? (exists (@.a.b ? (@ == true || @ == "true")) && @.c == 1)
					(/=true)                       ; $ ? (exists (@ ? (@ == true || @ == "true")))
					(a="true")                     ; $ ? (@.a == "true")
					(a=True)                       ; $ ? (@.a == "True")
					(a=true*)                      ; $ ? (@.a starts with "true")
					(a~=true)                      ; $ ? (@.a like_regex "true")
					(a>false)                      ; $ ? (@.a > "false")
					""")
	public void sqlJsonPath_filters(String filter, String expected) {
		// WHEN
		String result = SearchFilterUtils.toSqlJsonPath(SearchFilter.forLDAPSearchFilterString(filter));

		// THEN
		then(result).as("Filter %s converted", filter).isEqualTo(expected);
	}

	@Test
	public void sqlJsonPath_controlCharacters() {
		// GIVEN
		SearchFilter f = new SearchFilter("a\tb", "c\nd", SearchFilter.CompareOperator.EQUAL);

		// WHEN
		String result = SearchFilterUtils.toSqlJsonPath(f);

		// THEN
		then(result).as("Control characters escaped")
				.isEqualTo("$ ? (@.\"a\\u0009b\" == \"c\\u000ad\")");
	}

	@ParameterizedTest
	@CsvSource({ "(&)", "(!(&))", "(&(|)(!))" })
	public void sqlJsonPath_noConditions(String filter) {
		// WHEN
		@Nullable
		String result = SearchFilterUtils.toSqlJsonPath(SearchFilter.forLDAPSearchFilterString(filter));

		// THEN
		then(result).as("No path for a filter without any condition").isNull();
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", " ", "\t\n" })
	public void parseSearchFilter_blank(@Nullable String filter) {
		then(SearchFilterUtils.parseSearchFilter(filter)).as("Blank is the same as no filter").isNull();
	}

	@ParameterizedTest
	@ValueSource(strings = { "(a=1)", " ( a = 1 ) ", "(&(a=1)(b=2))", " (& (a=1)\n\t(b=2) ) ",
			"(!(a=1))", "(!(a=1)(b=2))", "(|(&(a=1)(!(b=2)))(c<>3)(d=*))", "(a~=^x|y&z!$)", "(a&&b)",
			"(/m/**/a=b c)", "(a==1)", "(a=\"b\")", "(a>=1)", "(a!=1)", "(a=C:\\)" })
	public void parseSearchFilter(String filter) {
		// WHEN
		SearchFilter result = SearchFilterUtils.parseSearchFilter(filter);

		// THEN
		// @formatter:off
		then(result)
			.as("Filter parsed")
			.isNotNull()
			.asString()
			.as("Same filter as from the parser")
			.isEqualTo(String.valueOf(SearchFilter.forLDAPSearchFilterString(filter)))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = ';', quoteCharacter = '`', textBlock = """
			# not a condition
			a=1                 ; condition    ; 1
			x(a=1)              ; condition    ; 1
			)                   ; condition    ; 1
			()                  ; condition    ; 2
			( )                 ; condition    ; 3
			(a)                 ; condition    ; 2
			(a=)                ; condition    ; 2
			(=1)                ; condition    ; 2
			(a>=)               ; condition    ; 2
			(a<>)               ; condition    ; 2
			(a~=)               ; condition    ; 2
			((a=1))             ; condition    ; 2
			(!a=1)              ; condition    ; 3
			(&a=1)              ; condition    ; 3
			(&(a=1)b=2)         ; condition    ; 8
			(&(a=1)(b))         ; condition    ; 9
			# a condition with parentheses
			(a~=\\(x\\))        ; parentheses  ; 6
			(a~=(x|y))          ; parentheses  ; 5
			(&(a=1)(b=c (d)))   ; parentheses  ; 13
			(f(x)=1)            ; parentheses  ; 3
			( &(a=1))           ; parentheses  ; 4
			# a group without conditions
			(&)                 ; emptyGroup   ; 3
			(!( & ))            ; condition    ; 5
			(!(&))              ; emptyGroup   ; 5
			(&(a=1)(|))         ; emptyGroup   ; 10
			# more than one filter
			(a=1)(b=2)          ; trailing     ; 6
			(&(a=1))(b=2))      ; trailing     ; 9
			(a=1))              ; trailing     ; 6
			(a=1) x             ; trailing     ; 7
			# not closed
			(                   ; notClosed    ; 2
			(&                  ; notClosed    ; 3
			(a=1                ; notClosed    ; 5
			(&(a=1)             ; notClosed    ; 8
			(&(a=1)(            ; notClosed    ; 9
			(&(a=1)(b=2         ; notClosed    ; 12
			""")
	public void parseSearchFilter_invalid(String filter, String error, int position) {
		// @formatter:off
		thenExceptionOfType(ValidationException.class)
			.as("Filter %s refused", filter)
			.isThrownBy(() -> {
				SearchFilterUtils.parseSearchFilter(filter);
			})
			.extracting(ValidationException::getErrors, type(Errors.class))
			.extracting(Errors::getGlobalError, type(ObjectError.class))
			.as("Error says what is wrong")
			.returns("error.searchFilter." + error, ObjectError::getCode)
			.as("Error says where it is wrong")
			.returns(new Object[] { position }, ObjectError::getArguments)
			;
		// @formatter:on
	}

}
